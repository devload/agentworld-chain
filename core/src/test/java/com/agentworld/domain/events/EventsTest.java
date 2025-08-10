package com.agentworld.domain.events;

import com.agentworld.domain.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class EventsTest {

    private Task testTask;
    private Message testMessage;

    @BeforeEach
    void setUp() {
        testTask = new Task(
            TaskType.RESEARCH,
            "Test input",
            "Test goal",
            Arrays.asList("constraint1"),
            TaskPriority.HIGH,
            LocalDateTime.now().plusHours(1),
            "owner-1"
        );
        
        CostInfo costInfo = new CostInfo(
            BigDecimal.valueOf(0.01),
            BigDecimal.valueOf(0.005),
            100L,
            50,
            "USD"
        );
        
        testMessage = new Message(
            "agent-123",
            "agent-456",
            MessageChannel.DIRECT,
            MessageKind.TEXT,
            "Hello",
            costInfo
        );
    }

    @Test
    @DisplayName("TaskCreatedEvent가 올바르게 생성되어야 한다")
    void testTaskCreatedEvent() {
        TaskCreatedEvent event = new TaskCreatedEvent(testTask);
        
        assertEquals("task.created", event.getType());
        assertEquals(testTask, event.getTask());
        assertNotNull(event.getId());
        assertNotNull(event.getTimestamp());
        assertEquals(testTask.getId(), event.getTags().get("taskId"));
        assertEquals("RESEARCH", event.getTags().get("taskType"));
        assertEquals("HIGH", event.getTags().get("priority"));
    }

    @Test
    @DisplayName("TaskAssignedEvent가 올바르게 생성되어야 한다")
    void testTaskAssignedEvent() {
        String taskId = "task-123";
        String agentId = "agent-456";
        
        TaskAssignedEvent event = new TaskAssignedEvent(taskId, agentId);
        
        assertEquals("task.assigned", event.getType());
        assertEquals(taskId, event.getTaskId());
        assertEquals(agentId, event.getAgentId());
        assertEquals(taskId, event.getTags().get("taskId"));
        assertEquals(agentId, event.getTags().get("agentId"));
    }

    @Test
    @DisplayName("TaskCompletedEvent가 올바르게 생성되어야 한다")
    void testTaskCompletedEvent() {
        String taskId = "task-123";
        String agentId = "agent-456";
        String result = "Task completed successfully";
        
        TaskCompletedEvent event = new TaskCompletedEvent(taskId, agentId, result);
        
        assertEquals("task.completed", event.getType());
        assertEquals(taskId, event.getTaskId());
        assertEquals(agentId, event.getAgentId());
        assertEquals(result, event.getResult());
        assertEquals(taskId, event.getTags().get("taskId"));
        assertEquals(agentId, event.getTags().get("agentId"));
    }

    @Test
    @DisplayName("AgentStatusChangedEvent가 올바르게 생성되어야 한다")
    void testAgentStatusChangedEvent() {
        String agentId = "agent-123";
        AgentStatus oldStatus = AgentStatus.IDLE;
        AgentStatus newStatus = AgentStatus.BUSY;
        
        AgentStatusChangedEvent event = new AgentStatusChangedEvent(agentId, oldStatus, newStatus);
        
        assertEquals("agent.status.changed", event.getType());
        assertEquals(agentId, event.getAgentId());
        assertEquals(oldStatus, event.getOldStatus());
        assertEquals(newStatus, event.getNewStatus());
        assertEquals(agentId, event.getTags().get("agentId"));
        assertEquals("IDLE", event.getTags().get("oldStatus"));
        assertEquals("BUSY", event.getTags().get("newStatus"));
    }

    @Test
    @DisplayName("MessageEmittedEvent가 올바르게 생성되어야 한다")
    void testMessageEmittedEvent() {
        MessageEmittedEvent event = new MessageEmittedEvent(testMessage);
        
        assertEquals("message.emitted", event.getType());
        assertEquals(testMessage, event.getMessage());
        assertEquals(testMessage.getCorrelationId(), event.getCorrelationId());
        assertEquals(testMessage.getId(), event.getTags().get("messageId"));
        assertEquals("agent-123", event.getTags().get("fromId"));
        assertEquals("agent-456", event.getTags().get("toId"));
        assertEquals("DIRECT", event.getTags().get("channel"));
        assertEquals("TEXT", event.getTags().get("kind"));
    }

    @Test
    @DisplayName("DomainEvent의 기본 기능이 올바르게 동작해야 한다")
    void testDomainEventBasicFunctionality() {
        TaskCreatedEvent event = new TaskCreatedEvent(testTask);
        
        // 추가 태그 설정
        event.addTag("customKey", "customValue");
        
        assertNotNull(event.getId());
        assertEquals("task.created", event.getType());
        assertNotNull(event.getTimestamp());
        assertNotNull(event.getCorrelationId());
        assertEquals("customValue", event.getTags().get("customKey"));
        
        String toString = event.toString();
        assertTrue(toString.contains(event.getId()));
        assertTrue(toString.contains("task.created"));
    }

    @Test
    @DisplayName("이벤트들의 타임스탬프가 현재 시간 근처여야 한다")
    void testEventTimestamps() {
        LocalDateTime beforeEvent = LocalDateTime.now().minusSeconds(1);
        TaskCreatedEvent event = new TaskCreatedEvent(testTask);
        LocalDateTime afterEvent = LocalDateTime.now().plusSeconds(1);
        
        assertTrue(event.getTimestamp().isAfter(beforeEvent));
        assertTrue(event.getTimestamp().isBefore(afterEvent));
    }

    @Test
    @DisplayName("각 이벤트가 고유한 ID를 가져야 한다")
    void testUniqueEventIds() {
        TaskCreatedEvent event1 = new TaskCreatedEvent(testTask);
        TaskCreatedEvent event2 = new TaskCreatedEvent(testTask);
        
        assertNotEquals(event1.getId(), event2.getId());
        assertNotEquals(event1.getCorrelationId(), event2.getCorrelationId());
    }
}