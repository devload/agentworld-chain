package com.agentworld.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class RunMetricsTest {

    private RunMetrics metrics;

    @BeforeEach
    void setUp() {
        metrics = new RunMetrics();
    }

    @Test
    @DisplayName("RunMetrics 생성 시 기본값이 올바르게 설정되어야 한다")
    void testRunMetricsCreation() {
        assertNull(metrics.getStartTime());
        assertNull(metrics.getEndTime());
        assertEquals(0L, metrics.getDurationMs());
        assertEquals(BigDecimal.ZERO, metrics.getTotalCost());
        assertEquals(0, metrics.getMessagesProcessed());
        assertEquals(0, metrics.getToolCallsExecuted());
        assertFalse(metrics.isCompleted());
    }

    @Test
    @DisplayName("start 메서드 호출 시 시작 시간이 설정되어야 한다")
    void testStart() {
        metrics.start();
        
        assertNotNull(metrics.getStartTime());
        assertNull(metrics.getEndTime());
        assertEquals(0L, metrics.getDurationMs());
        assertFalse(metrics.isCompleted());
    }

    @Test
    @DisplayName("complete 메서드 호출 시 종료 시간과 duration이 설정되어야 한다")
    void testComplete() {
        metrics.start();
        
        try {
            Thread.sleep(10); // 최소한의 duration을 위한 대기
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        metrics.complete();
        
        assertNotNull(metrics.getStartTime());
        assertNotNull(metrics.getEndTime());
        assertTrue(metrics.getDurationMs() >= 0);
        assertTrue(metrics.isCompleted());
    }

    @Test
    @DisplayName("fail 메서드 호출 시 종료 시간과 duration이 설정되어야 한다")
    void testFail() {
        metrics.start();
        
        try {
            Thread.sleep(10);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        metrics.fail();
        
        assertNotNull(metrics.getStartTime());
        assertNotNull(metrics.getEndTime());
        assertTrue(metrics.getDurationMs() >= 0);
        assertFalse(metrics.isCompleted()); // fail 시에는 completed가 false여야 함
    }

    @Test
    @DisplayName("비용 추가가 올바르게 동작해야 한다")
    void testAddCost() {
        CostInfo cost1 = new CostInfo(new BigDecimal("0.01"), new BigDecimal("0.005"), 100L, 50, "USD");
        CostInfo cost2 = new CostInfo(new BigDecimal("0.02"), new BigDecimal("0.010"), 200L, 100, "USD");
        
        metrics.addCost(cost1);
        metrics.addCost(cost2);
        
        BigDecimal expectedTotal = new BigDecimal("0.045");
        assertEquals(expectedTotal, metrics.getTotalCost());
    }

    @Test
    @DisplayName("메시지 카운터가 올바르게 증가해야 한다")
    void testIncrementMessages() {
        assertEquals(0, metrics.getMessagesProcessed());
        
        metrics.incrementMessages();
        assertEquals(1, metrics.getMessagesProcessed());
        
        metrics.incrementMessages();
        assertEquals(2, metrics.getMessagesProcessed());
    }

    @Test
    @DisplayName("툴 호출 카운터가 올바르게 증가해야 한다")
    void testIncrementToolCalls() {
        assertEquals(0, metrics.getToolCallsExecuted());
        
        metrics.incrementToolCalls();
        assertEquals(1, metrics.getToolCallsExecuted());
        
        metrics.incrementToolCalls();
        assertEquals(2, metrics.getToolCallsExecuted());
    }

    @Test
    @DisplayName("복합 시나리오에서 메트릭스가 올바르게 동작해야 한다")
    void testComplexScenario() {
        // 실행 시작
        metrics.start();
        assertNotNull(metrics.getStartTime());
        
        // 메시지 처리
        metrics.incrementMessages();
        metrics.incrementMessages();
        assertEquals(2, metrics.getMessagesProcessed());
        
        // 툴 호출
        metrics.incrementToolCalls();
        assertEquals(1, metrics.getToolCallsExecuted());
        
        // 비용 추가
        CostInfo cost = new CostInfo(new BigDecimal("0.015"), new BigDecimal("0.008"), 150L, 75, "USD");
        metrics.addCost(cost);
        assertEquals(new BigDecimal("0.023"), metrics.getTotalCost());
        
        // 완료
        try {
            Thread.sleep(5);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        metrics.complete();
        
        assertTrue(metrics.isCompleted());
        assertTrue(metrics.getDurationMs() >= 0);
        assertNotNull(metrics.getEndTime());
    }

    @Test
    @DisplayName("시작하지 않고 complete/fail 호출 시 duration이 0이어야 한다")
    void testCompleteWithoutStart() {
        metrics.complete();
        
        assertNull(metrics.getStartTime());
        assertNotNull(metrics.getEndTime());
        assertEquals(0L, metrics.getDurationMs());
        assertTrue(metrics.isCompleted());
    }

    @Test
    @DisplayName("toString 메서드가 올바른 형식을 반환해야 한다")
    void testToString() {
        metrics.start();
        metrics.incrementMessages();
        metrics.incrementToolCalls();
        metrics.addCost(new CostInfo(new BigDecimal("0.01"), new BigDecimal("0.005"), 100L, 50, "USD"));
        
        try {
            Thread.sleep(5);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        metrics.complete();
        
        String toString = metrics.toString();
        
        assertTrue(toString.contains("duration"));
        assertTrue(toString.contains("cost"));
        assertTrue(toString.contains("messages=1"));
        assertTrue(toString.contains("tools=1"));
    }
}