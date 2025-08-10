package com.agentworld.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TaskTest {

    private Task task;
    private List<String> constraints;
    private LocalDateTime deadline;

    @BeforeEach
    void setUp() {
        constraints = Arrays.asList("max_cost: $5", "timeout: 30min", "language: Korean");
        deadline = LocalDateTime.now().plusHours(2);
        task = new Task(
            TaskType.RESEARCH,
            "Find latest AI trends in 2024",
            "Comprehensive research report on AI trends",
            constraints,
            TaskPriority.HIGH,
            deadline,
            "team-research"
        );
    }

    @Test
    @DisplayName("Task 생성 시 기본값이 올바르게 설정되어야 한다")
    void testTaskCreation() {
        assertNotNull(task.getId());
        assertEquals(TaskType.RESEARCH, task.getType());
        assertEquals("Find latest AI trends in 2024", task.getInput());
        assertEquals("Comprehensive research report on AI trends", task.getGoal());
        assertEquals(constraints, task.getConstraints());
        assertEquals(TaskPriority.HIGH, task.getPriority());
        assertEquals(deadline, task.getDeadline());
        assertEquals("team-research", task.getOwnerId());
        assertEquals(TaskStatus.PENDING, task.getStatus());
        assertNull(task.getAssignedAgentId());
        assertNotNull(task.getCreatedAt());
        assertNotNull(task.getUpdatedAt());
        assertNull(task.getResult());
        assertNull(task.getErrorMessage());
        assertTrue(task.getContext().isEmpty());
    }

    @Test
    @DisplayName("Task 할당 시 상태가 ASSIGNED로 변경되어야 한다")
    void testAssignTask() {
        String agentId = "agent-123";
        LocalDateTime beforeAssign = task.getUpdatedAt();
        
        try {
            Thread.sleep(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        task.assign(agentId);
        
        assertEquals(agentId, task.getAssignedAgentId());
        assertEquals(TaskStatus.ASSIGNED, task.getStatus());
        assertTrue(task.getUpdatedAt().isAfter(beforeAssign));
    }

    @Test
    @DisplayName("Task 시작 시 상태가 RUNNING으로 변경되어야 한다")
    void testStartTask() {
        LocalDateTime beforeStart = task.getUpdatedAt();
        
        try {
            Thread.sleep(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        task.start();
        
        assertEquals(TaskStatus.RUNNING, task.getStatus());
        assertTrue(task.getUpdatedAt().isAfter(beforeStart));
    }

    @Test
    @DisplayName("Task 완료 시 결과와 함께 상태가 COMPLETED로 변경되어야 한다")
    void testCompleteTask() {
        String result = "AI trends research completed successfully";
        LocalDateTime beforeComplete = task.getUpdatedAt();
        
        try {
            Thread.sleep(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        task.complete(result);
        
        assertEquals(result, task.getResult());
        assertEquals(TaskStatus.COMPLETED, task.getStatus());
        assertTrue(task.getUpdatedAt().isAfter(beforeComplete));
    }

    @Test
    @DisplayName("Task 실패 시 에러메시지와 함께 상태가 FAILED로 변경되어야 한다")
    void testFailTask() {
        String errorMessage = "API rate limit exceeded";
        LocalDateTime beforeFail = task.getUpdatedAt();
        
        try {
            Thread.sleep(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        task.fail(errorMessage);
        
        assertEquals(errorMessage, task.getErrorMessage());
        assertEquals(TaskStatus.FAILED, task.getStatus());
        assertTrue(task.getUpdatedAt().isAfter(beforeFail));
    }

    @Test
    @DisplayName("Task 취소 시 상태가 CANCELLED로 변경되어야 한다")
    void testCancelTask() {
        LocalDateTime beforeCancel = task.getUpdatedAt();
        
        try {
            Thread.sleep(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        task.cancel();
        
        assertEquals(TaskStatus.CANCELLED, task.getStatus());
        assertTrue(task.getUpdatedAt().isAfter(beforeCancel));
    }

    @Test
    @DisplayName("Task 라이프사이클이 올바르게 동작해야 한다")
    void testTaskLifecycle() {
        // 1. 생성 -> PENDING
        assertEquals(TaskStatus.PENDING, task.getStatus());
        
        // 2. 할당 -> ASSIGNED
        task.assign("agent-123");
        assertEquals(TaskStatus.ASSIGNED, task.getStatus());
        assertEquals("agent-123", task.getAssignedAgentId());
        
        // 3. 시작 -> RUNNING
        task.start();
        assertEquals(TaskStatus.RUNNING, task.getStatus());
        
        // 4. 완료 -> COMPLETED
        task.complete("Task completed successfully");
        assertEquals(TaskStatus.COMPLETED, task.getStatus());
        assertEquals("Task completed successfully", task.getResult());
    }

    @Test
    @DisplayName("TaskPriority 값이 올바르게 설정되어야 한다")
    void testTaskPriority() {
        assertEquals(1, TaskPriority.LOW.getValue());
        assertEquals(2, TaskPriority.NORMAL.getValue());
        assertEquals(3, TaskPriority.HIGH.getValue());
        assertEquals(4, TaskPriority.URGENT.getValue());
        assertEquals(5, TaskPriority.CRITICAL.getValue());
    }

    @Test
    @DisplayName("toString 메서드가 올바른 형식을 반환해야 한다")
    void testToString() {
        task.assign("agent-456");
        String toString = task.toString();
        
        assertTrue(toString.contains(task.getId()));
        assertTrue(toString.contains("RESEARCH"));
        assertTrue(toString.contains("ASSIGNED"));
        assertTrue(toString.contains("agent-456"));
    }
}