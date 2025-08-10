package com.agentworld.application;

import com.agentworld.domain.*;
import com.agentworld.domain.events.TaskAssignedEvent;
import com.agentworld.domain.events.TaskCompletedEvent;
import com.agentworld.ports.AgentRepository;
import com.agentworld.ports.TaskRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.*;

@Service
public class SimpleWorkflowEngine implements WorkflowEngine {
    
    private static final Logger logger = LoggerFactory.getLogger(SimpleWorkflowEngine.class);
    
    private final AgentRepository agentRepository;
    private final TaskRepository taskRepository;
    private final AgentOrchestrator orchestrator;
    private final EventBus eventBus;
    private final ExecutorService executorService;
    private final Map<String, Run> activeRuns;
    private final Map<String, Run> runsByTaskId;
    private final Map<String, CompletableFuture<Run>> runFutures;
    
    public SimpleWorkflowEngine(AgentRepository agentRepository, 
                               TaskRepository taskRepository,
                               AgentOrchestrator orchestrator,
                               EventBus eventBus) {
        this.agentRepository = agentRepository;
        this.taskRepository = taskRepository;
        this.orchestrator = orchestrator;
        this.eventBus = eventBus;
        this.executorService = Executors.newCachedThreadPool(r -> {
            Thread t = new Thread(r);
            t.setName("workflow-executor-" + t.getId());
            t.setDaemon(true);
            return t;
        });
        this.activeRuns = new ConcurrentHashMap<>();
        this.runsByTaskId = new ConcurrentHashMap<>();
        this.runFutures = new ConcurrentHashMap<>();
    }
    
    @Override
    public CompletableFuture<Run> startWorkflow(Task task) {
        logger.info("Starting workflow for task: {}", task.getId());
        
        // Create new run
        List<String> agentIds = List.of(); // Will be populated when agents are assigned
        Run run = new Run(task.getId(), agentIds);
        activeRuns.put(run.getId(), run);
        runsByTaskId.put(task.getId(), run);
        
        CompletableFuture<Run> future = CompletableFuture.supplyAsync(() -> {
            try {
                return executeWorkflow(task, run);
            } catch (Exception e) {
                logger.error("Workflow execution failed for task: {}", task.getId(), e);
                run.fail(e.getMessage());
                return run;
            }
        }, executorService);
        
        runFutures.put(run.getId(), future);
        return future;
    }
    
    private Run executeWorkflow(Task task, Run run) throws Exception {
        run.start();
        logger.info("Executing workflow for task: {} in run: {}", task.getId(), run.getId());
        
        // 1. Find available agents
        List<Agent> availableAgents = agentRepository.findByStatus(AgentStatus.IDLE);
        if (availableAgents.isEmpty()) {
            throw new IllegalStateException("No available agents found");
        }
        
        // 2. Assign best agent
        Agent assignedAgent = orchestrator.assignBestAgent(task, availableAgents).get(30, TimeUnit.SECONDS);
        task.assign(assignedAgent.getId());
        taskRepository.save(task);
        
        // Update run with assigned agent
        run.getAgentIds().clear();
        run.getAgentIds().add(assignedAgent.getId());
        
        // Publish assignment event
        eventBus.publishAsync(new TaskAssignedEvent(task.getId(), assignedAgent.getId()));
        
        logger.info("Assigned task {} to agent {}", task.getId(), assignedAgent.getName());
        
        // 3. Execute task
        task.start();
        taskRepository.save(task);
        
        String result = orchestrator.executeTask(task, assignedAgent).get(5, TimeUnit.MINUTES);
        
        // 4. Complete task and run
        task.complete(result);
        taskRepository.save(task);
        
        run.complete();
        
        // Publish completion event
        eventBus.publishAsync(new TaskCompletedEvent(task.getId(), assignedAgent.getId(), result));
        
        logger.info("Completed workflow for task: {} with result length: {}", task.getId(), result.length());
        
        return run;
    }
    
    @Override
    public CompletableFuture<Void> pauseRun(String runId) {
        return CompletableFuture.runAsync(() -> {
            Run run = activeRuns.get(runId);
            if (run != null && run.getStatus() == RunStatus.RUNNING) {
                run.pause();
                logger.info("Paused run: {}", runId);
            }
        }, executorService);
    }
    
    @Override
    public CompletableFuture<Void> resumeRun(String runId) {
        return CompletableFuture.runAsync(() -> {
            Run run = activeRuns.get(runId);
            if (run != null && run.getStatus() == RunStatus.PAUSED) {
                run.resume();
                logger.info("Resumed run: {}", runId);
            }
        }, executorService);
    }
    
    @Override
    public CompletableFuture<Void> cancelRun(String runId) {
        return CompletableFuture.runAsync(() -> {
            // Cancel the future if it exists
            CompletableFuture<Run> future = runFutures.get(runId);
            if (future != null) {
                future.cancel(true);
                runFutures.remove(runId);
            }
            
            // Update run status
            Run run = activeRuns.get(runId);
            if (run != null) {
                run.fail("Cancelled by user");
                
                // Cancel associated task
                Optional<Task> task = taskRepository.findById(run.getTaskId());
                task.ifPresent(t -> {
                    t.cancel();
                    taskRepository.save(t);
                });
                
                logger.info("Cancelled run: {}", runId);
            }
            
            activeRuns.remove(runId);
            // Also remove from task ID lookup
            if (run != null) {
                runsByTaskId.remove(run.getTaskId());
            }
        }, executorService);
    }
    
    @Override
    public Run getRunStatus(String runId) {
        // Try to find by run ID first, then by task ID
        Run run = activeRuns.get(runId);
        if (run == null) {
            run = runsByTaskId.get(runId);
        }
        return run;
    }
    
    @Override
    public void shutdown() {
        logger.info("Shutting down workflow engine...");
        
        // Cancel all active runs
        runFutures.values().forEach(future -> future.cancel(true));
        runFutures.clear();
        activeRuns.clear();
        runsByTaskId.clear();
        
        // Shutdown executor
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(30, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
        
        logger.info("Workflow engine shutdown completed");
    }
}