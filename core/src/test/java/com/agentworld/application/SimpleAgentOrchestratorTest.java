package com.agentworld.application;

import com.agentworld.domain.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class SimpleAgentOrchestratorTest {

    private SimpleAgentOrchestrator orchestrator;
    private Task testTask;
    private Agent researchAgent;
    private Agent codeAgent;
    private Agent generalAgent;

    @BeforeEach
    void setUp() {
        orchestrator = new SimpleAgentOrchestrator();

        testTask = new Task(
            TaskType.RESEARCH,
            "Research on AI agents",
            "Find latest information about AI agent architectures",
            Arrays.asList("peer-reviewed only"),
            TaskPriority.HIGH,
            LocalDateTime.now().plusHours(2),
            "user-1"
        );

        researchAgent = new Agent("research-agent-1", "Research Specialist");
        researchAgent.setPolicy("high-priority specialist");
        
        codeAgent = new Agent("code-dev-1", "Code Developer");
        codeAgent.setPolicy("development focused");
        
        generalAgent = new Agent("general-assistant", "General Assistant");
        generalAgent.setPolicy("");
    }

    @Test
    @DisplayName("최적의 에이전트 할당이 올바르게 동작해야 한다")
    void testAssignBestAgent() throws Exception {
        // Given
        List<Agent> availableAgents = Arrays.asList(researchAgent, codeAgent, generalAgent);

        // When
        CompletableFuture<Agent> result = orchestrator.assignBestAgent(testTask, availableAgents);
        Agent assignedAgent = result.get(5, TimeUnit.SECONDS);

        // Then
        assertNotNull(assignedAgent);
        // Research agent should be selected for research task
        assertEquals(researchAgent.getId(), assignedAgent.getId());
    }

    @Test
    @DisplayName("사용 가능한 에이전트가 없으면 예외를 발생시켜야 한다")
    void testAssignBestAgentWithEmptyList() {
        // Given
        List<Agent> availableAgents = Arrays.asList();

        // When & Then
        assertThrows(Exception.class, () -> {
            CompletableFuture<Agent> result = orchestrator.assignBestAgent(testTask, availableAgents);
            result.get(5, TimeUnit.SECONDS);
        });
    }

    @Test
    @DisplayName("작업 실행이 성공적으로 완료되어야 한다")
    void testExecuteTask() throws Exception {
        // When
        CompletableFuture<String> result = orchestrator.executeTask(testTask, researchAgent);
        String taskResult = result.get(10, TimeUnit.SECONDS);

        // Then
        assertNotNull(taskResult);
        assertFalse(taskResult.trim().isEmpty());
        assertTrue(taskResult.contains(researchAgent.getName()));
        assertTrue(taskResult.toLowerCase().contains("research"));
    }

    @Test
    @DisplayName("에이전트 가용성 확인이 올바르게 동작해야 한다")
    void testIsAgentAvailable() {
        // Given - idle agent with low memory usage
        Agent availableAgent = new Agent("available-agent", "Available Agent");
        availableAgent.setMemoryUsage(0.5); // 50% memory usage

        // Given - busy agent
        Agent busyAgent = new Agent("busy-agent", "Busy Agent");
        busyAgent.assignTask("some-task-id");

        // Given - agent with high memory usage
        Agent highMemoryAgent = new Agent("high-memory-agent", "High Memory Agent");
        highMemoryAgent.setMemoryUsage(0.9); // 90% memory usage

        // When & Then
        assertTrue(orchestrator.isAgentAvailable(availableAgent));
        assertFalse(orchestrator.isAgentAvailable(busyAgent));
        assertFalse(orchestrator.isAgentAvailable(highMemoryAgent));
    }

    @Test
    @DisplayName("에이전트-작업 호환성 계산이 올바르게 동작해야 한다")
    void testCalculateAgentTaskCompatibility() {
        // Test different task types with specialized agents
        Task researchTask = createTask(TaskType.RESEARCH);
        Task codeTask = createTask(TaskType.CODE);
        Task writeTask = createTask(TaskType.WRITE);

        // Research agent should have high compatibility with research tasks
        double researchCompatibility = orchestrator.calculateAgentTaskCompatibility(researchAgent, researchTask);
        double codeCompatibility = orchestrator.calculateAgentTaskCompatibility(researchAgent, codeTask);

        assertTrue(researchCompatibility > codeCompatibility, 
                  "Research agent should be more compatible with research tasks");

        // Code agent should have high compatibility with code tasks
        double codeAgentCodeCompatibility = orchestrator.calculateAgentTaskCompatibility(codeAgent, codeTask);
        double codeAgentResearchCompatibility = orchestrator.calculateAgentTaskCompatibility(codeAgent, researchTask);

        assertTrue(codeAgentCodeCompatibility > codeAgentResearchCompatibility,
                  "Code agent should be more compatible with code tasks");

        // All compatibility scores should be between 0 and 1
        assertTrue(researchCompatibility >= 0.0 && researchCompatibility <= 1.0);
        assertTrue(codeCompatibility >= 0.0 && codeCompatibility <= 1.0);
        assertTrue(codeAgentCodeCompatibility >= 0.0 && codeAgentCodeCompatibility <= 1.0);
        assertTrue(codeAgentResearchCompatibility >= 0.0 && codeAgentResearchCompatibility <= 1.0);
    }

    @Test
    @DisplayName("다양한 작업 타입에 대한 호환성 점수가 올바르게 계산되어야 한다")
    void testTaskTypeCompatibilityScoring() {
        Agent writerAgent = new Agent("content-writer", "Content Writer");
        Agent qaAgent = new Agent("qa-reviewer", "QA Reviewer");
        Agent analystAgent = new Agent("data-analyst", "Data Analyst");

        Task writeTask = createTask(TaskType.WRITE);
        Task reviewTask = createTask(TaskType.REVIEW);
        Task analyzeTask = createTask(TaskType.ANALYZE);

        // Writer agent should excel at writing tasks
        double writerWriteScore = orchestrator.calculateAgentTaskCompatibility(writerAgent, writeTask);
        double writerReviewScore = orchestrator.calculateAgentTaskCompatibility(writerAgent, reviewTask);
        assertTrue(writerWriteScore > writerReviewScore);

        // QA agent should excel at review tasks
        double qaReviewScore = orchestrator.calculateAgentTaskCompatibility(qaAgent, reviewTask);
        double qaWriteScore = orchestrator.calculateAgentTaskCompatibility(qaAgent, writeTask);
        assertTrue(qaReviewScore > qaWriteScore);

        // Analyst agent should excel at analysis tasks
        double analystAnalyzeScore = orchestrator.calculateAgentTaskCompatibility(analystAgent, analyzeTask);
        double analystWriteScore = orchestrator.calculateAgentTaskCompatibility(analystAgent, writeTask);
        assertTrue(analystAnalyzeScore > analystWriteScore);
    }

    @Test
    @DisplayName("높은 메모리 사용률을 가진 에이전트의 호환성 점수가 감소해야 한다")
    void testMemoryUsageImpactOnCompatibility() {
        // Create two identical agents with different memory usage
        Agent lowMemoryAgent = new Agent("low-memory-agent", "Research Specialist");
        lowMemoryAgent.setMemoryUsage(0.2); // 20% memory usage

        Agent highMemoryAgent = new Agent("high-memory-agent", "Research Specialist");
        highMemoryAgent.setMemoryUsage(0.9); // 90% memory usage

        Task researchTask = createTask(TaskType.RESEARCH);

        double lowMemoryScore = orchestrator.calculateAgentTaskCompatibility(lowMemoryAgent, researchTask);
        double highMemoryScore = orchestrator.calculateAgentTaskCompatibility(highMemoryAgent, researchTask);

        assertTrue(lowMemoryScore > highMemoryScore,
                  "Agent with lower memory usage should have higher compatibility score");
    }

    @Test
    @DisplayName("정책 호환성이 점수에 반영되어야 한다")
    void testPolicyCompatibilityImpact() {
        Agent highPriorityAgent = new Agent("hp-agent", "High Priority Agent");
        highPriorityAgent.setPolicy("high-priority specialist");

        Agent batchAgent = new Agent("batch-agent", "Batch Processing Agent");
        batchAgent.setPolicy("batch processing optimized");

        Task highPriorityTask = new Task(
            TaskType.RESEARCH,
            "Urgent research",
            "Urgent analysis needed",
            Arrays.asList(),
            TaskPriority.HIGH,
            LocalDateTime.now().plusHours(1),
            "user-1"
        );

        Task lowPriorityTask = new Task(
            TaskType.RESEARCH,
            "Background research",
            "Non-urgent analysis",
            Arrays.asList(),
            TaskPriority.LOW,
            LocalDateTime.now().plusDays(1),
            "user-1"
        );

        double highPriorityAgentHighTask = orchestrator.calculateAgentTaskCompatibility(highPriorityAgent, highPriorityTask);
        double highPriorityAgentLowTask = orchestrator.calculateAgentTaskCompatibility(highPriorityAgent, lowPriorityTask);
        
        double batchAgentLowTask = orchestrator.calculateAgentTaskCompatibility(batchAgent, lowPriorityTask);
        double batchAgentHighTask = orchestrator.calculateAgentTaskCompatibility(batchAgent, highPriorityTask);

        // High priority agent should prefer high priority tasks
        assertTrue(highPriorityAgentHighTask >= highPriorityAgentLowTask);
        
        // Batch agent should prefer low priority tasks
        assertTrue(batchAgentLowTask >= batchAgentHighTask);
    }

    @Test
    @DisplayName("작업 결과 생성이 작업 타입에 따라 다르게 동작해야 한다")
    void testGenerateTaskResultForDifferentTypes() throws Exception {
        Task[] tasks = {
            createTask(TaskType.RESEARCH),
            createTask(TaskType.WRITE),
            createTask(TaskType.CODE),
            createTask(TaskType.ANALYZE),
            createTask(TaskType.REVIEW)
        };

        for (Task task : tasks) {
            CompletableFuture<String> result = orchestrator.executeTask(task, generalAgent);
            String taskResult = result.get(10, TimeUnit.SECONDS);

            assertNotNull(taskResult);
            assertFalse(taskResult.trim().isEmpty());
            assertTrue(taskResult.contains(generalAgent.getName()));
            
            // Check that result contains task type specific keywords
            String lowerResult = taskResult.toLowerCase();
            switch (task.getType()) {
                case RESEARCH -> assertTrue(lowerResult.contains("research") || lowerResult.contains("sources"));
                case WRITE -> assertTrue(lowerResult.contains("written") || lowerResult.contains("words"));
                case CODE -> assertTrue(lowerResult.contains("code") || lowerResult.contains("functions"));
                case ANALYZE -> assertTrue(lowerResult.contains("analysis") || lowerResult.contains("patterns"));
                case REVIEW -> assertTrue(lowerResult.contains("review") || lowerResult.contains("issues"));
            }
        }
    }

    private Task createTask(TaskType taskType) {
        return new Task(
            taskType,
            "Test input for " + taskType,
            "Test goal for " + taskType,
            Arrays.asList("constraint1"),
            TaskPriority.NORMAL,
            LocalDateTime.now().plusHours(1),
            "test-user"
        );
    }
}