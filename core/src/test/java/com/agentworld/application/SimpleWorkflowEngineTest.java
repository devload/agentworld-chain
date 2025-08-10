package com.agentworld.application;

import com.agentworld.domain.*;
import com.agentworld.domain.events.TaskAssignedEvent;
import com.agentworld.domain.events.TaskCompletedEvent;
import com.agentworld.ports.AgentRepository;
import com.agentworld.ports.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SimpleWorkflowEngineTest {

    @Mock
    private AgentRepository agentRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private AgentOrchestrator orchestrator;

    @Mock
    private EventBus eventBus;

    private SimpleWorkflowEngine workflowEngine;
    private Task testTask;
    private Agent testAgent;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        workflowEngine = new SimpleWorkflowEngine(agentRepository, taskRepository, orchestrator, eventBus);

        testTask = new Task(
            TaskType.RESEARCH,
            "Test task input",
            "Complete the research task",
            Arrays.asList("constraint1"),
            TaskPriority.HIGH,
            LocalDateTime.now().plusHours(1),
            "owner-1"
        );

        testAgent = new Agent("test-agent", "Test Agent");
    }

    @Test
    @DisplayName("워크플로우 시작이 성공적으로 동작해야 한다")
    void testStartWorkflow() throws Exception {
        // Given
        when(agentRepository.findByStatus(AgentStatus.IDLE))
            .thenReturn(Arrays.asList(testAgent));
        when(orchestrator.assignBestAgent(eq(testTask), any()))
            .thenReturn(CompletableFuture.completedFuture(testAgent));
        when(orchestrator.executeTask(testTask, testAgent))
            .thenReturn(CompletableFuture.completedFuture("Task completed successfully"));
        when(eventBus.publishAsync(any()))
            .thenReturn(CompletableFuture.completedFuture(null));

        // When
        CompletableFuture<Run> result = workflowEngine.startWorkflow(testTask);
        Run run = result.get(10, TimeUnit.SECONDS);

        // Then
        assertNotNull(run);
        assertEquals(RunStatus.DONE, run.getStatus());
        assertEquals(testTask.getId(), run.getTaskId());
        assertEquals(1, run.getAgentIds().size());
        assertEquals(testAgent.getId(), run.getAgentIds().get(0));

        // Verify interactions
        verify(agentRepository).findByStatus(AgentStatus.IDLE);
        verify(orchestrator).assignBestAgent(eq(testTask), any());
        verify(orchestrator).executeTask(testTask, testAgent);
        verify(taskRepository, times(3)).save(testTask);
        
        ArgumentCaptor<TaskAssignedEvent> assignedEventCaptor = ArgumentCaptor.forClass(TaskAssignedEvent.class);
        ArgumentCaptor<TaskCompletedEvent> completedEventCaptor = ArgumentCaptor.forClass(TaskCompletedEvent.class);
        verify(eventBus).publishAsync(assignedEventCaptor.capture());
        verify(eventBus).publishAsync(completedEventCaptor.capture());
    }

    @Test
    @DisplayName("사용 가능한 에이전트가 없으면 실패해야 한다")
    void testStartWorkflowWithNoAvailableAgents() throws Exception {
        // Given
        when(agentRepository.findByStatus(AgentStatus.IDLE))
            .thenReturn(Arrays.asList());

        // When
        CompletableFuture<Run> result = workflowEngine.startWorkflow(testTask);
        Run run = result.get(10, TimeUnit.SECONDS);

        // Then
        assertEquals(RunStatus.FAILED, run.getStatus());
        assertTrue(run.getError().contains("No available agents found"));
    }

    @Test
    @DisplayName("에이전트 할당이 실패하면 워크플로우가 실패해야 한다")
    void testStartWorkflowWithAgentAssignmentFailure() throws Exception {
        // Given
        when(agentRepository.findByStatus(AgentStatus.IDLE))
            .thenReturn(Arrays.asList(testAgent));
        when(orchestrator.assignBestAgent(eq(testTask), any()))
            .thenReturn(CompletableFuture.failedFuture(new RuntimeException("Assignment failed")));

        // When
        CompletableFuture<Run> result = workflowEngine.startWorkflow(testTask);
        Run run = result.get(10, TimeUnit.SECONDS);

        // Then
        assertEquals(RunStatus.FAILED, run.getStatus());
        assertTrue(run.getError().contains("Assignment failed"));
    }

    @Test
    @DisplayName("작업 실행이 실패하면 워크플로우가 실패해야 한다")
    void testStartWorkflowWithTaskExecutionFailure() throws Exception {
        // Given
        when(agentRepository.findByStatus(AgentStatus.IDLE))
            .thenReturn(Arrays.asList(testAgent));
        when(orchestrator.assignBestAgent(eq(testTask), any()))
            .thenReturn(CompletableFuture.completedFuture(testAgent));
        when(orchestrator.executeTask(testTask, testAgent))
            .thenReturn(CompletableFuture.failedFuture(new RuntimeException("Execution failed")));
        when(eventBus.publishAsync(any()))
            .thenReturn(CompletableFuture.completedFuture(null));

        // When
        CompletableFuture<Run> result = workflowEngine.startWorkflow(testTask);
        Run run = result.get(10, TimeUnit.SECONDS);

        // Then
        assertEquals(RunStatus.FAILED, run.getStatus());
        assertTrue(run.getError().contains("Execution failed"));
    }

    @Test
    @DisplayName("실행 일시정지가 올바르게 동작해야 한다")
    void testPauseRun() throws Exception {
        // Given
        when(agentRepository.findByStatus(AgentStatus.IDLE))
            .thenReturn(Arrays.asList(testAgent));
        when(orchestrator.assignBestAgent(eq(testTask), any()))
            .thenReturn(CompletableFuture.completedFuture(testAgent));
        when(orchestrator.executeTask(testTask, testAgent))
            .thenReturn(CompletableFuture.supplyAsync(() -> {
                try {
                    Thread.sleep(5000); // Simulate long-running task
                    return "Task completed";
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            }));
        when(eventBus.publishAsync(any()))
            .thenReturn(CompletableFuture.completedFuture(null));

        // Start workflow
        CompletableFuture<Run> workflowFuture = workflowEngine.startWorkflow(testTask);
        Thread.sleep(100); // Wait for workflow to start

        // Get the run ID
        Run run = workflowEngine.getRunStatus(testTask.getId());
        assertNotNull(run);

        // When - pause the run
        CompletableFuture<Void> pauseResult = workflowEngine.pauseRun(run.getId());
        pauseResult.get(5, TimeUnit.SECONDS);

        // Then
        Run pausedRun = workflowEngine.getRunStatus(run.getId());
        assertEquals(RunStatus.PAUSED, pausedRun.getStatus());
    }

    @Test
    @DisplayName("실행 재개가 올바르게 동작해야 한다")
    void testResumeRun() throws Exception {
        // Given - create a paused run
        when(agentRepository.findByStatus(AgentStatus.IDLE))
            .thenReturn(Arrays.asList(testAgent));
        when(orchestrator.assignBestAgent(eq(testTask), any()))
            .thenReturn(CompletableFuture.completedFuture(testAgent));
        when(orchestrator.executeTask(testTask, testAgent))
            .thenReturn(CompletableFuture.supplyAsync(() -> {
                try {
                    Thread.sleep(5000);
                    return "Task completed";
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            }));
        when(eventBus.publishAsync(any()))
            .thenReturn(CompletableFuture.completedFuture(null));

        CompletableFuture<Run> workflowFuture = workflowEngine.startWorkflow(testTask);
        Thread.sleep(100);

        Run run = workflowEngine.getRunStatus(testTask.getId());
        workflowEngine.pauseRun(run.getId()).get(5, TimeUnit.SECONDS);

        // When - resume the run
        CompletableFuture<Void> resumeResult = workflowEngine.resumeRun(run.getId());
        resumeResult.get(5, TimeUnit.SECONDS);

        // Then
        Run resumedRun = workflowEngine.getRunStatus(run.getId());
        assertEquals(RunStatus.RUNNING, resumedRun.getStatus());
    }

    @Test
    @DisplayName("실행 취소가 올바르게 동작해야 한다")
    void testCancelRun() throws Exception {
        // Given
        when(agentRepository.findByStatus(AgentStatus.IDLE))
            .thenReturn(Arrays.asList(testAgent));
        when(orchestrator.assignBestAgent(eq(testTask), any()))
            .thenReturn(CompletableFuture.completedFuture(testAgent));
        when(orchestrator.executeTask(testTask, testAgent))
            .thenReturn(CompletableFuture.supplyAsync(() -> {
                try {
                    Thread.sleep(10000);
                    return "Task completed";
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            }));
        when(eventBus.publishAsync(any()))
            .thenReturn(CompletableFuture.completedFuture(null));
        when(taskRepository.findById(testTask.getId()))
            .thenReturn(Optional.of(testTask));

        CompletableFuture<Run> workflowFuture = workflowEngine.startWorkflow(testTask);
        Thread.sleep(100);

        Run run = workflowEngine.getRunStatus(testTask.getId());
        assertNotNull(run);

        // When - cancel the run
        CompletableFuture<Void> cancelResult = workflowEngine.cancelRun(run.getId());
        cancelResult.get(5, TimeUnit.SECONDS);

        // Then
        Run cancelledRun = workflowEngine.getRunStatus(run.getId());
        assertNull(cancelledRun); // Run should be removed from active runs
        
        // Verify task was cancelled
        verify(taskRepository).save(argThat(task -> task.getStatus() == TaskStatus.CANCELLED));
    }

    @Test
    @DisplayName("실행 상태 조회가 올바르게 동작해야 한다")
    void testGetRunStatus() throws Exception {
        // Given
        when(agentRepository.findByStatus(AgentStatus.IDLE))
            .thenReturn(Arrays.asList(testAgent));
        when(orchestrator.assignBestAgent(eq(testTask), any()))
            .thenReturn(CompletableFuture.completedFuture(testAgent));
        when(orchestrator.executeTask(testTask, testAgent))
            .thenReturn(CompletableFuture.completedFuture("Task completed"));
        when(eventBus.publishAsync(any()))
            .thenReturn(CompletableFuture.completedFuture(null));

        CompletableFuture<Run> workflowFuture = workflowEngine.startWorkflow(testTask);
        Thread.sleep(100);

        // When
        Run run = workflowEngine.getRunStatus(testTask.getId());

        // Then
        assertNotNull(run);
        assertEquals(testTask.getId(), run.getTaskId());
        assertTrue(run.getStatus() == RunStatus.RUNNING || run.getStatus() == RunStatus.DONE);
    }

    @Test
    @DisplayName("존재하지 않는 실행 ID로 상태 조회 시 null을 반환해야 한다")
    void testGetRunStatusForNonExistentRun() {
        // When
        Run run = workflowEngine.getRunStatus("non-existent-run-id");

        // Then
        assertNull(run);
    }

    @Test
    @DisplayName("워크플로우 엔진 종료가 올바르게 동작해야 한다")
    void testShutdown() {
        // When
        assertDoesNotThrow(() -> workflowEngine.shutdown());

        // Then - should not throw any exceptions
    }
}