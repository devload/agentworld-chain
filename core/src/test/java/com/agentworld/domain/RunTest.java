package com.agentworld.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RunTest {

    private Run run;
    private List<String> agentIds;

    @BeforeEach
    void setUp() {
        agentIds = Arrays.asList("agent-123", "agent-456", "agent-789");
        run = new Run("task-001", agentIds);
    }

    @Test
    @DisplayName("Run 생성 시 기본값이 올바르게 설정되어야 한다")
    void testRunCreation() {
        assertNotNull(run.getId());
        assertEquals("task-001", run.getTaskId());
        assertEquals(agentIds, run.getAgentIds());
        assertEquals(RunStatus.PENDING, run.getStatus());
        assertNotNull(run.getMetrics());
        assertNotNull(run.getCreatedAt());
        assertNotNull(run.getUpdatedAt());
        assertNull(run.getCompletedAt());
        assertNull(run.getErrorMessage());
        assertTrue(run.getContext().isEmpty());
    }

    @Test
    @DisplayName("Run 시작 시 상태가 RUNNING으로 변경되어야 한다")
    void testStartRun() {
        LocalDateTime beforeStart = run.getUpdatedAt();
        
        try {
            Thread.sleep(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        run.start();
        
        assertEquals(RunStatus.RUNNING, run.getStatus());
        assertTrue(run.getUpdatedAt().isAfter(beforeStart));
        assertNotNull(run.getMetrics().getStartTime());
    }

    @Test
    @DisplayName("Run 일시정지 시 상태가 PAUSED로 변경되어야 한다")
    void testPauseRun() {
        LocalDateTime beforePause = run.getUpdatedAt();
        
        try {
            Thread.sleep(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        run.pause();
        
        assertEquals(RunStatus.PAUSED, run.getStatus());
        assertTrue(run.getUpdatedAt().isAfter(beforePause));
    }

    @Test
    @DisplayName("Run 재개 시 상태가 RUNNING으로 변경되어야 한다")
    void testResumeRun() {
        run.pause();
        LocalDateTime beforeResume = run.getUpdatedAt();
        
        try {
            Thread.sleep(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        run.resume();
        
        assertEquals(RunStatus.RUNNING, run.getStatus());
        assertTrue(run.getUpdatedAt().isAfter(beforeResume));
    }

    @Test
    @DisplayName("Run 완료 시 상태가 DONE으로 변경되고 completedAt이 설정되어야 한다")
    void testCompleteRun() {
        run.start(); // 시작 시간 설정
        LocalDateTime beforeComplete = run.getUpdatedAt();
        
        try {
            Thread.sleep(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        run.complete();
        
        assertEquals(RunStatus.DONE, run.getStatus());
        assertNotNull(run.getCompletedAt());
        assertTrue(run.getUpdatedAt().isAfter(beforeComplete));
        assertTrue(run.getMetrics().isCompleted());
        assertTrue(run.getMetrics().getDurationMs() >= 0);
    }

    @Test
    @DisplayName("Run 실패 시 상태가 FAILED로 변경되고 에러메시지가 설정되어야 한다")
    void testFailRun() {
        run.start(); // 시작 시간 설정
        String errorMessage = "Agent connection lost";
        LocalDateTime beforeFail = run.getUpdatedAt();
        
        try {
            Thread.sleep(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        run.fail(errorMessage);
        
        assertEquals(RunStatus.FAILED, run.getStatus());
        assertEquals(errorMessage, run.getErrorMessage());
        assertNotNull(run.getCompletedAt());
        assertTrue(run.getUpdatedAt().isAfter(beforeFail));
        assertTrue(run.getMetrics().getDurationMs() >= 0);
    }

    @Test
    @DisplayName("Run 라이프사이클이 올바르게 동작해야 한다")
    void testRunLifecycle() {
        // 1. 생성 -> PENDING
        assertEquals(RunStatus.PENDING, run.getStatus());
        
        // 2. 시작 -> RUNNING  
        run.start();
        assertEquals(RunStatus.RUNNING, run.getStatus());
        
        // 3. 일시정지 -> PAUSED
        run.pause();
        assertEquals(RunStatus.PAUSED, run.getStatus());
        
        // 4. 재개 -> RUNNING
        run.resume();
        assertEquals(RunStatus.RUNNING, run.getStatus());
        
        // 5. 완료 -> DONE
        run.complete();
        assertEquals(RunStatus.DONE, run.getStatus());
        assertTrue(run.getMetrics().isCompleted());
    }

    @Test
    @DisplayName("toString 메서드가 올바른 형식을 반환해야 한다")
    void testToString() {
        String toString = run.toString();
        
        assertTrue(toString.contains(run.getId()));
        assertTrue(toString.contains("task-001"));
        assertTrue(toString.contains("PENDING"));
        assertTrue(toString.contains("3")); // agent count
    }
}