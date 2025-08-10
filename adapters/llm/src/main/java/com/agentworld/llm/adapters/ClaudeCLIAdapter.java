package com.agentworld.llm.adapters;

import com.agentworld.domain.Task;
import com.agentworld.llm.ports.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;

/**
 * Claude CLI를 사용한 LLM Provider 구현
 */
@Component
public class ClaudeCLIAdapter implements LLMProvider {
    
    private static final Logger logger = LoggerFactory.getLogger(ClaudeCLIAdapter.class);
    
    private final ExecutorService executor;
    private final ObjectMapper objectMapper;
    private final Bucket rateLimiter;
    private final Map<String, LLMSession> activeSessions;
    private LLMUsage currentUsage;
    
    @Value("${claude.cli.path:claude}")
    private String claudeCliPath;
    
    @Value("${claude.cli.model:claude-3-sonnet}")
    private String defaultModel;
    
    @Value("${claude.cli.max-tokens:4096}")
    private int maxTokens;
    
    @Value("${claude.cli.temperature:0.7}")
    private double temperature;
    
    public ClaudeCLIAdapter() {
        this.executor = Executors.newCachedThreadPool();
        this.objectMapper = new ObjectMapper();
        this.activeSessions = new ConcurrentHashMap<>();
        this.currentUsage = LLMUsage.empty();
        
        // Rate limiting: 5 requests per minute (Claude CLI rate limit)
        Bandwidth limit = Bandwidth.classic(5, Refill.intervally(5, Duration.ofMinutes(1)));
        this.rateLimiter = Bucket.builder()
            .addLimit(limit)
            .build();
    }
    
    @Override
    public CompletableFuture<LLMResponse> execute(Task task, String systemPrompt, String userPrompt) {
        return CompletableFuture.supplyAsync(() -> {
            Path requestFile = null;
            Path responseFile = null;
            try {
                // Rate limiting
                rateLimiter.asBlocking().consume(1);
                
                long startTime = System.currentTimeMillis();
                
                // Create temporary files
                requestFile = Files.createTempFile("claude_request_", ".md");
                responseFile = Files.createTempFile("claude_response_", ".md");
                
                // Write request to file
                String requestContent = formatRequest(task, systemPrompt, userPrompt);
                Files.writeString(requestFile, requestContent);
                
                logger.info("Executing Claude CLI for task: {} with request file: {}", 
                           task.getId(), requestFile);
                
                // Build command using pipe
                String prompt = buildPrompt(systemPrompt);
                String shellCommand = String.format(
                    "cat %s | %s -p \"%s\" > %s",
                    requestFile.toString(),
                    claudeCliPath,
                    escapeShellArg(prompt),
                    responseFile.toString()
                );
                
                // Execute command through shell
                ProcessBuilder pb = new ProcessBuilder("sh", "-c", shellCommand);
                pb.redirectErrorStream(true);
                Process process = pb.start();
                
                // Wait for completion
                boolean finished = process.waitFor(60, TimeUnit.SECONDS);
                if (!finished) {
                    process.destroyForcibly();
                    throw new RuntimeException("Claude CLI timeout after 60 seconds");
                }
                
                if (process.exitValue() != 0) {
                    // Read error output
                    StringBuilder error = new StringBuilder();
                    try (BufferedReader reader = new BufferedReader(
                            new InputStreamReader(process.getInputStream()))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            error.append(line).append("\n");
                        }
                    }
                    throw new RuntimeException("Claude CLI failed: " + error.toString());
                }
                
                // Read response from file
                String response = Files.readString(responseFile).trim();
                
                long latency = System.currentTimeMillis() - startTime;
                
                // Parse response and estimate tokens (rough estimate: 1 token ≈ 4 chars)
                int promptTokens = (systemPrompt.length() + userPrompt.length()) / 4;
                int completionTokens = response.length() / 4;
                
                LLMResponse llmResponse = LLMResponse.of(
                    response,
                    defaultModel,
                    promptTokens,
                    completionTokens,
                    latency
                );
                
                // Update usage
                currentUsage = currentUsage.addRequest(
                    llmResponse.totalTokens(),
                    llmResponse.costUsd()
                );
                
                logger.info("Claude CLI completed in {}ms, tokens: {}", 
                           latency, llmResponse.totalTokens());
                
                return llmResponse;
                
            } catch (Exception e) {
                logger.error("Claude CLI execution failed", e);
                throw new RuntimeException("Failed to execute Claude CLI", e);
            } finally {
                // Clean up temporary files
                try {
                    if (requestFile != null) Files.deleteIfExists(requestFile);
                    if (responseFile != null) Files.deleteIfExists(responseFile);
                } catch (IOException e) {
                    logger.warn("Failed to delete temporary files", e);
                }
            }
        }, executor);
    }
    
    @Override
    public CompletableFuture<LLMSession> startSession(String sessionId, String systemPrompt) {
        return CompletableFuture.supplyAsync(() -> {
            LLMSession session = new LLMSession(systemPrompt);
            activeSessions.put(session.getId(), session);
            logger.info("Started Claude CLI session: {}", session.getId());
            return session;
        }, executor);
    }
    
    @Override
    public CompletableFuture<LLMResponse> sendMessage(LLMSession session, String message) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                // Rate limiting
                rateLimiter.asBlocking().consume(1);
                
                long startTime = System.currentTimeMillis();
                
                // Add message to session
                session.addMessage("user", message);
                
                // Build conversation context
                StringBuilder context = new StringBuilder();
                for (LLMSession.Message msg : session.getMessages()) {
                    context.append(msg.role()).append(": ").append(msg.content()).append("\n\n");
                }
                
                // Execute with context
                List<String> command = buildCommand(session.getSystemPrompt(), context.toString());
                
                ProcessBuilder pb = new ProcessBuilder(command);
                Process process = pb.start();
                
                // Write input if needed
                if (message != null && !message.isEmpty()) {
                    try (OutputStreamWriter writer = new OutputStreamWriter(process.getOutputStream())) {
                        writer.write(message);
                        writer.flush();
                    }
                }
                
                // Read output
                StringBuilder output = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        output.append(line).append("\n");
                    }
                }
                
                process.waitFor(60, TimeUnit.SECONDS);
                
                long latency = System.currentTimeMillis() - startTime;
                String response = output.toString().trim();
                
                // Add response to session
                session.addMessage("assistant", response);
                
                // Estimate tokens
                int promptTokens = context.length() / 4;
                int completionTokens = response.length() / 4;
                
                LLMResponse llmResponse = LLMResponse.of(
                    response,
                    defaultModel,
                    promptTokens,
                    completionTokens,
                    latency
                );
                
                // Update session usage
                session.updateUsage(llmResponse.totalTokens(), llmResponse.costUsd());
                
                // Update global usage
                currentUsage = currentUsage.addRequest(
                    llmResponse.totalTokens(),
                    llmResponse.costUsd()
                );
                
                return llmResponse;
                
            } catch (Exception e) {
                logger.error("Failed to send message in session", e);
                throw new RuntimeException("Failed to send message", e);
            }
        }, executor);
    }
    
    @Override
    public void endSession(LLMSession session) {
        activeSessions.remove(session.getId());
        logger.info("Ended Claude CLI session: {} (tokens: {}, cost: ${:.4f})", 
                   session.getId(), session.getTotalTokensUsed(), session.getTotalCostUsd());
    }
    
    @Override
    public String getName() {
        return "Claude CLI Adapter";
    }
    
    @Override
    public boolean isAvailable() {
        try {
            // Check if claude CLI is available
            Process process = new ProcessBuilder(claudeCliPath, "--version")
                .start();
            boolean finished = process.waitFor(5, TimeUnit.SECONDS);
            return finished && process.exitValue() == 0;
        } catch (Exception e) {
            logger.warn("Claude CLI not available: {}", e.getMessage());
            return false;
        }
    }
    
    @Override
    public LLMUsage getUsage() {
        return currentUsage;
    }
    
    private List<String> buildCommand(String systemPrompt, String userPrompt) {
        List<String> command = new ArrayList<>();
        command.add(claudeCliPath);
        
        // Add model if specified
        if (defaultModel != null && !defaultModel.isEmpty()) {
            command.add("--model");
            command.add(defaultModel);
        }
        
        // Add max tokens
        command.add("--max-tokens");
        command.add(String.valueOf(maxTokens));
        
        // Add temperature
        command.add("--temperature");
        command.add(String.valueOf(temperature));
        
        // Add system prompt if provided
        if (systemPrompt != null && !systemPrompt.isEmpty()) {
            command.add("--system");
            command.add(systemPrompt);
        }
        
        // Add user prompt
        command.add(userPrompt);
        
        return command;
    }
    
    public void shutdown() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
    
    /**
     * Format request content for file
     */
    private String formatRequest(Task task, String systemPrompt, String userPrompt) {
        StringBuilder sb = new StringBuilder();
        sb.append("# Task Request\n\n");
        
        sb.append("## Task Information\n");
        sb.append("- ID: ").append(task.getId()).append("\n");
        sb.append("- Type: ").append(task.getType()).append("\n");
        sb.append("- Goal: ").append(task.getGoal()).append("\n\n");
        
        if (task.getInput() != null && !task.getInput().isEmpty()) {
            sb.append("## Input\n");
            sb.append(task.getInput()).append("\n\n");
        }
        
        if (systemPrompt != null && !systemPrompt.isEmpty()) {
            sb.append("## System Context\n");
            sb.append(systemPrompt).append("\n\n");
        }
        
        sb.append("## Request\n");
        sb.append(userPrompt).append("\n");
        
        return sb.toString();
    }
    
    /**
     * Build prompt for Claude CLI
     */
    private String buildPrompt(String systemPrompt) {
        if (systemPrompt != null && !systemPrompt.isEmpty()) {
            return systemPrompt + "\n\nPlease read the task from the input and provide a comprehensive response:";
        }
        return "Please read the task from the input and provide a comprehensive response:";
    }
    
    /**
     * Escape shell arguments
     */
    private String escapeShellArg(String arg) {
        return arg.replace("\"", "\\\"")
                  .replace("$", "\\$")
                  .replace("`", "\\`")
                  .replace("\\", "\\\\");
    }
}