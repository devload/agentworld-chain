package com.agentworld.application;

import com.agentworld.domain.DomainEvent;
import com.agentworld.domain.events.TaskCreatedEvent;
import com.agentworld.domain.events.AgentStatusChangedEvent;
import com.agentworld.domain.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.AfterEach;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryEventBusTest {

    private InMemoryEventBus eventBus;
    private Task testTask;
    private AtomicInteger handlerCallCount;
    private CountDownLatch latch;

    @BeforeEach
    void setUp() {
        eventBus = new InMemoryEventBus();
        testTask = new Task(
            TaskType.RESEARCH,
            "Test input",
            "Test goal",
            Arrays.asList("constraint1"),
            TaskPriority.HIGH,
            LocalDateTime.now().plusHours(1),
            "owner-1"
        );
        handlerCallCount = new AtomicInteger(0);
        latch = new CountDownLatch(1);
    }

    @AfterEach
    void tearDown() {
        if (eventBus != null) {
            eventBus.shutdown();
        }
    }

    @Test
    @DisplayName("이벤트 발행 시 구독한 핸들러가 호출되어야 한다")
    void testPublishEvent() {
        TaskCreatedEvent event = new TaskCreatedEvent(testTask);
        
        eventBus.subscribe("task.created", e -> {
            handlerCallCount.incrementAndGet();
            latch.countDown();
        });
        
        eventBus.publish(event);
        
        assertEquals(1, handlerCallCount.get());
        assertEquals(1, eventBus.getEventHistory(10).size());
    }

    @Test
    @DisplayName("여러 핸들러가 같은 이벤트 타입을 구독할 수 있어야 한다")
    void testMultipleHandlers() throws InterruptedException {
        TaskCreatedEvent event = new TaskCreatedEvent(testTask);
        CountDownLatch multiLatch = new CountDownLatch(2);
        
        eventBus.subscribe("task.created", e -> {
            handlerCallCount.incrementAndGet();
            multiLatch.countDown();
        });
        
        eventBus.subscribe("task.created", e -> {
            handlerCallCount.incrementAndGet();
            multiLatch.countDown();
        });
        
        eventBus.publish(event);
        
        assertTrue(multiLatch.await(1, TimeUnit.SECONDS));
        assertEquals(2, handlerCallCount.get());
        assertEquals(2, eventBus.getHandlerCount("task.created"));
    }

    @Test
    @DisplayName("클래스 기반 구독이 올바르게 동작해야 한다")
    void testClassBasedSubscription() {
        TaskCreatedEvent event = new TaskCreatedEvent(testTask);
        
        eventBus.subscribe(TaskCreatedEvent.class, e -> {
            handlerCallCount.incrementAndGet();
            assertTrue(e instanceof TaskCreatedEvent);
            latch.countDown();
        });
        
        eventBus.publish(event);
        
        assertEquals(1, handlerCallCount.get());
    }

    @Test
    @DisplayName("구독 해제가 올바르게 동작해야 한다")
    void testUnsubscribe() {
        TaskCreatedEvent event = new TaskCreatedEvent(testTask);
        
        EventHandler handler = e -> handlerCallCount.incrementAndGet();
        
        eventBus.subscribe("task.created", handler);
        eventBus.publish(event);
        assertEquals(1, handlerCallCount.get());
        
        eventBus.unsubscribe("task.created", handler);
        eventBus.publish(event);
        assertEquals(1, handlerCallCount.get()); // 증가하지 않아야 함
        
        assertEquals(0, eventBus.getHandlerCount("task.created"));
    }

    @Test
    @DisplayName("비동기 이벤트 발행이 올바르게 동작해야 한다")
    void testAsyncPublish() throws Exception {
        TaskCreatedEvent event = new TaskCreatedEvent(testTask);
        
        eventBus.subscribe("task.created", e -> {
            handlerCallCount.incrementAndGet();
            latch.countDown();
        });
        
        eventBus.publishAsync(event).get(1, TimeUnit.SECONDS);
        
        assertTrue(latch.await(1, TimeUnit.SECONDS));
        assertEquals(1, handlerCallCount.get());
    }

    @Test
    @DisplayName("이벤트 히스토리가 올바르게 관리되어야 한다")
    void testEventHistory() {
        TaskCreatedEvent event1 = new TaskCreatedEvent(testTask);
        AgentStatusChangedEvent event2 = new AgentStatusChangedEvent("agent-1", AgentStatus.IDLE, AgentStatus.BUSY);
        
        eventBus.publish(event1);
        eventBus.publish(event2);
        
        List<DomainEvent> history = eventBus.getEventHistory(10);
        assertEquals(2, history.size());
        assertEquals("task.created", history.get(0).getType());
        assertEquals("agent.status.changed", history.get(1).getType());
    }

    @Test
    @DisplayName("히스토리 제한이 올바르게 동작해야 한다")
    void testEventHistoryLimit() {
        List<DomainEvent> history = eventBus.getEventHistory(1);
        assertTrue(history.size() <= 1);
    }

    @Test
    @DisplayName("핸들러에서 예외가 발생해도 다른 핸들러에 영향을 주지 않아야 한다")
    void testHandlerExceptionHandling() throws InterruptedException {
        TaskCreatedEvent event = new TaskCreatedEvent(testTask);
        CountDownLatch successLatch = new CountDownLatch(1);
        
        // 예외를 던지는 핸들러
        eventBus.subscribe("task.created", e -> {
            throw new RuntimeException("Test exception");
        });
        
        // 정상 핸들러
        eventBus.subscribe("task.created", e -> {
            handlerCallCount.incrementAndGet();
            successLatch.countDown();
        });
        
        eventBus.publish(event);
        
        assertTrue(successLatch.await(1, TimeUnit.SECONDS));
        assertEquals(1, handlerCallCount.get());
    }

    @Test
    @DisplayName("구독된 이벤트 타입 목록을 조회할 수 있어야 한다")
    void testGetSubscribedEventTypes() {
        eventBus.subscribe("task.created", e -> {});
        eventBus.subscribe("agent.status.changed", e -> {});
        
        assertEquals(2, eventBus.getSubscribedEventTypes().size());
        assertTrue(eventBus.getSubscribedEventTypes().contains("task.created"));
        assertTrue(eventBus.getSubscribedEventTypes().contains("agent.status.changed"));
    }

    @Test
    @DisplayName("이벤트 타입 이름 변환이 올바르게 동작해야 한다")
    void testEventTypeNameConversion() {
        // TaskCreatedEvent -> "task.created"
        eventBus.subscribe(TaskCreatedEvent.class, e -> handlerCallCount.incrementAndGet());
        
        TaskCreatedEvent event = new TaskCreatedEvent(testTask);
        eventBus.publish(event);
        
        assertEquals(1, handlerCallCount.get());
        assertEquals(1, eventBus.getHandlerCount("task.created"));
    }
}