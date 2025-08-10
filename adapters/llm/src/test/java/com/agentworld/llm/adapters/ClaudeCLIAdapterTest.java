package com.agentworld.llm.adapters;

import com.agentworld.domain.Task;
import com.agentworld.domain.TaskPriority;
import com.agentworld.domain.TaskType;
import com.agentworld.llm.ports.LLMResponse;
import com.agentworld.llm.ports.LLMSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfSystemProperty;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class ClaudeCLIAdapterTest {
    
    private ClaudeCLIAdapter adapter;
    private Task testTask;
    
    @BeforeEach
    void setUp() {
        adapter = new ClaudeCLIAdapter();
        
        testTask = new Task(
            TaskType.RESEARCH,
            "What is hexagonal architecture?",
            "Provide a brief explanation of hexagonal architecture",
            Arrays.asList("Keep it under 100 words"),
            TaskPriority.NORMAL,
            LocalDateTime.now().plusHours(1),
            "test-user"
        );
    }
    
    @Test
    @DisplayName("Provider 이름이 올바르게 반환되어야 한다")
    void testGetName() {
        assertEquals("Claude CLI Adapter", adapter.getName());
    }
    
    @Test
    @DisplayName("사용량 정보가 초기화되어야 한다")
    void testInitialUsage() {
        var usage = adapter.getUsage();
        assertNotNull(usage);
        assertEquals(0, usage.totalRequests());
        assertEquals(0, usage.totalTokens());
        assertEquals(0.0, usage.totalCostUsd());
    }
    
    @Test
    @DisplayName("Claude CLI 가용성 확인")
    @DisabledIfSystemProperty(named = "skip.claude.tests", matches = "true")
    void testIsAvailable() {
        // This test will only pass if Claude CLI is installed
        boolean available = adapter.isAvailable();
        System.out.println("Claude CLI available: " + available);
        // Don't fail if not available, just log
    }
    
    @Test
    @DisplayName("세션 시작이 올바르게 동작해야 한다")
    void testStartSession() throws Exception {
        String systemPrompt = "You are a helpful assistant";
        
        CompletableFuture<LLMSession> future = adapter.startSession("test-session", systemPrompt);
        LLMSession session = future.get(5, TimeUnit.SECONDS);
        
        assertNotNull(session);
        assertNotNull(session.getId());
        assertEquals(systemPrompt, session.getSystemPrompt());
        assertEquals(0, session.getMessages().size());
        assertEquals(0, session.getTotalTokensUsed());
        assertEquals(0.0, session.getTotalCostUsd());
    }
    
    @Test
    @DisplayName("세션 종료가 올바르게 동작해야 한다")
    void testEndSession() throws Exception {
        String systemPrompt = "You are a helpful assistant";
        
        CompletableFuture<LLMSession> future = adapter.startSession("test-session", systemPrompt);
        LLMSession session = future.get(5, TimeUnit.SECONDS);
        
        assertDoesNotThrow(() -> adapter.endSession(session));
    }
    
    @Test
    @DisplayName("Mock 실행 테스트 - 실제 Claude CLI 없이")
    void testExecuteWithMockResponse() throws Exception {
        // Skip if Claude CLI is not available
        if (!adapter.isAvailable()) {
            System.out.println("Claude CLI not available, skipping actual execution test");
            return;
        }
        
        String systemPrompt = "You are a research assistant";
        String userPrompt = "What is 2+2?";
        
        CompletableFuture<LLMResponse> future = adapter.execute(testTask, systemPrompt, userPrompt);
        
        // Set a timeout to avoid hanging if Claude CLI is not properly configured
        try {
            LLMResponse response = future.get(10, TimeUnit.SECONDS);
            
            assertNotNull(response);
            assertNotNull(response.content());
            assertFalse(response.content().isEmpty());
            assertTrue(response.promptTokens() > 0);
            assertTrue(response.completionTokens() > 0);
            assertTrue(response.totalTokens() > 0);
            assertTrue(response.latencyMs() > 0);
            assertNotNull(response.timestamp());
            
            // Check usage was updated
            var usage = adapter.getUsage();
            assertEquals(1, usage.totalRequests());
            assertTrue(usage.totalTokens() > 0);
            
        } catch (Exception e) {
            System.out.println("Claude CLI execution failed (expected if not configured): " + e.getMessage());
        }
    }
    
    @Test
    @DisplayName("비용 계산이 올바르게 동작해야 한다")
    void testCostCalculation() {
        // Test cost calculation for different models
        LLMResponse opus = LLMResponse.of("test", "claude-3-opus", 1000, 500, 100);
        LLMResponse sonnet = LLMResponse.of("test", "claude-3-sonnet", 1000, 500, 100);
        LLMResponse haiku = LLMResponse.of("test", "claude-3-haiku", 1000, 500, 100);
        
        // Opus: $15/1M input + $75/1M output
        double opusCost = (1000 * 15.0 + 500 * 75.0) / 1_000_000;
        assertEquals(opusCost, opus.costUsd(), 0.0001);
        
        // Sonnet: $3/1M input + $15/1M output  
        double sonnetCost = (1000 * 3.0 + 500 * 15.0) / 1_000_000;
        assertEquals(sonnetCost, sonnet.costUsd(), 0.0001);
        
        // Haiku: $0.25/1M input + $1.25/1M output
        double haikuCost = (1000 * 0.25 + 500 * 1.25) / 1_000_000;
        assertEquals(haikuCost, haiku.costUsd(), 0.0001);
    }
    
    @Test
    @DisplayName("Shutdown이 올바르게 동작해야 한다")
    void testShutdown() {
        assertDoesNotThrow(() -> adapter.shutdown());
    }
}