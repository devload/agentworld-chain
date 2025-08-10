package com.agentworld.cli.commands;

import com.agentworld.application.SimpleWorkflowEngine;
import com.agentworld.domain.Agent;
import com.agentworld.domain.Run;
import com.agentworld.domain.Task;
import com.agentworld.llm.services.LLMAgentOrchestrator;
import com.agentworld.ports.AgentRepository;
import com.agentworld.ports.TaskRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Parameters;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Component
@Command(
    name = "run",
    description = "Execute task runs",
    mixinStandardHelpOptions = true,
    subcommands = {
        RunCommand.StartCommand.class
    }
)
public class RunCommand implements Runnable {

    @Override
    public void run() {
        System.out.println("Run execution commands:");
        System.out.println("  start <task-id>  - Start a new run for a task");
    }

    @Component
    @Lazy
    @Command(name = "start", description = "Start a new run for a task")
    static class StartCommand implements Runnable {
        
        @Parameters(index = "0", description = "Task ID")
        private String taskId;
        
        @Autowired
        private TaskRepository taskRepository;
        
        @Autowired
        private SimpleWorkflowEngine workflowEngine;
        
        @Autowired(required = false)
        private LLMAgentOrchestrator llmOrchestrator;
        
        @Autowired
        private AgentRepository agentRepository;
        
        @Override
        public void run() {
            try {
                // Find the task
                Task task = taskRepository.findById(taskId)
                    .orElseThrow(() -> new IllegalArgumentException("Task not found: " + taskId));
                
                System.out.println("\n=== Starting Task Execution ===");
                System.out.println("Task ID: " + task.getId());
                System.out.println("Goal: " + task.getGoal());
                System.out.println("Type: " + task.getType());
                System.out.println("Input: " + task.getInput());
                
                // Start workflow
                System.out.println("\n--- Starting workflow engine ---");
                CompletableFuture<Run> runFuture = workflowEngine.startWorkflow(task);
                
                // If LLM is available, execute the task with it
                if (llmOrchestrator != null) {
                    System.out.println("LLM orchestrator available, assigning agent...");
                    
                    // Get available agents
                    List<Agent> agents = agentRepository.findAll();
                    if (agents.isEmpty()) {
                        System.out.println("No agents available. Creating default agent...");
                        Agent defaultAgent = new Agent("Claude Assistant", "assistant");
                        agentRepository.save(defaultAgent);
                        agents = List.of(defaultAgent);
                    }
                    
                    // Assign best agent
                    CompletableFuture<Agent> agentFuture = 
                        llmOrchestrator.assignBestAgent(task, agents);
                    Agent agent = agentFuture.get(5, TimeUnit.SECONDS);
                    
                    if (agent != null) {
                        System.out.println("Assigned agent: " + agent.getName() + " (" + agent.getRole() + ")");
                        
                        // Execute task with agent via LLM
                        System.out.println("\n--- Executing with Claude CLI ---");
                        CompletableFuture<String> resultFuture = llmOrchestrator.executeTask(task, agent);
                        String result = resultFuture.get(30, TimeUnit.SECONDS);
                        
                        System.out.println("\n=== LLM Result ===");
                        System.out.println(result);
                        System.out.println("==================\n");
                    }
                } else {
                    System.out.println("LLM orchestrator not available");
                }
                
                // Get the run status
                Run run = runFuture.getNow(null);
                if (run != null) {
                    System.out.println("\n--- Run Status ---");
                    System.out.println("Run ID: " + run.getId());
                    System.out.println("Status: " + run.getStatus());
                    
                    if (run.getErrorMessage() != null) {
                        System.err.println("Error: " + run.getErrorMessage());
                    }
                }
                
            } catch (Exception e) {
                System.err.println("\nERROR: Failed to execute task");
                System.err.println("Reason: " + e.getMessage());
                if (e.getCause() != null) {
                    System.err.println("Cause: " + e.getCause().getMessage());
                }
                e.printStackTrace();
            }
        }
    }
}