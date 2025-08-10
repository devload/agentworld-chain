package com.agentworld.storage.adapters;

import com.agentworld.domain.DomainEvent;
import com.agentworld.domain.events.TaskCreatedEvent;
import com.agentworld.domain.events.AgentStatusChangedEvent;
import com.agentworld.domain.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JsonEventStoreTest {

    @TempDir
    Path tempDir;
    
    private JsonEventStore eventStore;
    private Task testTask;

    @BeforeEach
    void setUp() {
        String eventLogPath = tempDir.resolve("test-events.jsonl").toString();
        eventStore = new JsonEventStore(eventLogPath);
        
        testTask = new Task(
            TaskType.RESEARCH,
            "Test input",
            "Test goal",
            Arrays.asList("constraint1"),
            TaskPriority.HIGH,
            LocalDateTime.now().plusHours(1),
            "owner-1"
        );
    }

    @Test
    @DisplayName("단일 이벤트 저장이 올바르게 동작해야 한다")
    void testStoreSingleEvent() {
        TaskCreatedEvent event = new TaskCreatedEvent(testTask);
        
        eventStore.store(event);
        
        List<DomainEvent> storedEvents = eventStore.findAll();
        assertEquals(1, storedEvents.size());
        assertEquals("task.created", storedEvents.get(0).getType());
    }

    @Test
    @DisplayName("여러 이벤트 일괄 저장이 올바르게 동작해야 한다")
    void testStoreBatch() {
        TaskCreatedEvent event1 = new TaskCreatedEvent(testTask);
        TaskCreatedEvent event2 = new TaskCreatedEvent(testTask);
        
        eventStore.store(Arrays.asList(event1, event2));
        
        List<DomainEvent> storedEvents = eventStore.findAll();
        assertEquals(2, storedEvents.size());
    }

    @Test
    @DisplayName("이벤트 타입으로 조회가 올바르게 동작해야 한다")
    void testFindByType() {
        TaskCreatedEvent taskEvent = new TaskCreatedEvent(testTask);
        AgentStatusChangedEvent agentEvent = new AgentStatusChangedEvent("agent-1", AgentStatus.IDLE, AgentStatus.BUSY);
        
        eventStore.store(taskEvent);
        eventStore.store(agentEvent);
        
        List<DomainEvent> taskEvents = eventStore.findByType("task.created");
        List<DomainEvent> agentEvents = eventStore.findByType("agent.status.changed");
        
        assertEquals(1, taskEvents.size());
        assertEquals(1, agentEvents.size());
        assertEquals("task.created", taskEvents.get(0).getType());
        assertEquals("agent.status.changed", agentEvents.get(0).getType());
    }

    @Test
    @DisplayName("상관관계 ID로 조회가 올바르게 동작해야 한다")
    void testFindByCorrelationId() {
        TaskCreatedEvent event = new TaskCreatedEvent(testTask);
        String correlationId = event.getCorrelationId();
        
        eventStore.store(event);
        
        List<DomainEvent> events = eventStore.findByCorrelationId(correlationId);
        assertEquals(1, events.size());
        assertEquals(correlationId, events.get(0).getCorrelationId());
    }

    @Test
    @DisplayName("최근 이벤트 조회가 올바르게 동작해야 한다")
    void testFindRecent() {
        // 5개 이벤트 저장
        for (int i = 0; i < 5; i++) {
            TaskCreatedEvent event = new TaskCreatedEvent(testTask);
            eventStore.store(event);
        }
        
        List<DomainEvent> recent3 = eventStore.findRecent(3);
        assertEquals(3, recent3.size());
        
        List<DomainEvent> recentAll = eventStore.findRecent(10);
        assertEquals(5, recentAll.size());
    }

    @Test
    @DisplayName("이벤트 개수 조회가 올바르게 동작해야 한다")
    void testCount() {
        assertEquals(0, eventStore.count());
        
        TaskCreatedEvent event1 = new TaskCreatedEvent(testTask);
        eventStore.store(event1);
        assertEquals(1, eventStore.count());
        
        TaskCreatedEvent event2 = new TaskCreatedEvent(testTask);
        eventStore.store(event2);
        assertEquals(2, eventStore.count());
    }

    @Test
    @DisplayName("태그로 이벤트 조회가 올바르게 동작해야 한다")
    void testFindByTag() {
        TaskCreatedEvent event = new TaskCreatedEvent(testTask);
        eventStore.store(event);
        
        List<DomainEvent> events = eventStore.findByTag("taskType", "RESEARCH");
        assertEquals(1, events.size());
        
        List<DomainEvent> noEvents = eventStore.findByTag("taskType", "WRITE");
        assertEquals(0, noEvents.size());
    }

    @Test
    @DisplayName("빈 이벤트 로그 파일에서 조회 시 빈 리스트를 반환해야 한다")
    void testFindAllEmpty() {
        List<DomainEvent> events = eventStore.findAll();
        assertEquals(0, events.size());
        assertEquals(0, eventStore.count());
    }
}