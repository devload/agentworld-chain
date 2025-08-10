package com.agentworld.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AgentTest {

    private Agent agent;
    private List<String> skills;
    private List<String> tools;
    private AgentPolicy policy;

    @BeforeEach
    void setUp() {
        skills = Arrays.asList("research", "analysis", "writing");
        tools = Arrays.asList("web_search", "summarize", "translate");
        policy = new AgentPolicy("gpt-4o-mini", 2, BigDecimal.valueOf(10.0), 4000, true, 3);
        agent = new Agent("ResearchBot", "researcher", skills, tools, policy);
    }

    @Test
    @DisplayName("Agent 생성 시 기본값이 올바르게 설정되어야 한다")
    void testAgentCreation() {
        assertNotNull(agent.getId());
        assertEquals("ResearchBot", agent.getName());
        assertEquals("researcher", agent.getRole());
        assertEquals(skills, agent.getSkills());
        assertEquals(tools, agent.getTools());
        assertEquals(policy, agent.getPolicy());
        assertEquals(AgentStatus.IDLE, agent.getStatus());
        assertNotNull(agent.getCreatedAt());
        assertNotNull(agent.getLastActiveAt());
        assertTrue(agent.getMemory().isEmpty());
    }

    @Test
    @DisplayName("Agent 상태 업데이트 시 lastActiveAt이 갱신되어야 한다")
    void testUpdateStatus() {
        LocalDateTime beforeUpdate = agent.getLastActiveAt();
        
        // 약간의 시간 지연을 위해 sleep
        try {
            Thread.sleep(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        agent.updateStatus(AgentStatus.BUSY);
        
        assertEquals(AgentStatus.BUSY, agent.getStatus());
        assertTrue(agent.getLastActiveAt().isAfter(beforeUpdate));
    }

    @Test
    @DisplayName("Agent 메모리 업데이트가 올바르게 동작해야 한다")
    void testUpdateMemory() {
        LocalDateTime beforeUpdate = agent.getLastActiveAt();
        String key = "current_task";
        String value = "analyzing market trends";
        
        try {
            Thread.sleep(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        agent.updateMemory(key, value);
        
        assertEquals(value, agent.getMemory().get(key));
        assertTrue(agent.getLastActiveAt().isAfter(beforeUpdate));
    }

    @Test
    @DisplayName("Agent 메모리에 여러 값을 저장할 수 있어야 한다")
    void testMultipleMemoryUpdates() {
        agent.updateMemory("task_id", "task-123");
        agent.updateMemory("progress", 0.5);
        agent.updateMemory("context", Arrays.asList("research", "data"));
        
        assertEquals("task-123", agent.getMemory().get("task_id"));
        assertEquals(0.5, agent.getMemory().get("progress"));
        assertEquals(Arrays.asList("research", "data"), agent.getMemory().get("context"));
        assertEquals(3, agent.getMemory().size());
    }

    @Test
    @DisplayName("toString 메서드가 올바른 형식을 반환해야 한다")
    void testToString() {
        String toString = agent.toString();
        
        assertTrue(toString.contains(agent.getId()));
        assertTrue(toString.contains("ResearchBot"));
        assertTrue(toString.contains("researcher"));
        assertTrue(toString.contains("IDLE"));
    }

    @Test
    @DisplayName("AgentPolicy 기본값이 올바르게 설정되어야 한다")
    void testDefaultPolicy() {
        AgentPolicy defaultPolicy = AgentPolicy.defaultPolicy();
        
        assertEquals("gpt-4o-mini", defaultPolicy.modelName());
        assertEquals(1, defaultPolicy.maxConcurrency());
        assertEquals(BigDecimal.valueOf(5.0), defaultPolicy.budgetUsd());
        assertEquals(4000, defaultPolicy.maxTokensPerRequest());
        assertTrue(defaultPolicy.enableCaching());
        assertEquals(3, defaultPolicy.retryAttempts());
    }
}