package com.agentworld.application;

import com.agentworld.domain.DomainEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.*;

public class InMemoryEventBus implements EventBus {
    private static final Logger logger = LoggerFactory.getLogger(InMemoryEventBus.class);
    
    private final Map<String, Set<EventHandler>> handlers = new ConcurrentHashMap<>();
    private final ExecutorService executorService;
    private final List<DomainEvent> eventHistory = new CopyOnWriteArrayList<>();
    private final int maxHistorySize;

    public InMemoryEventBus() {
        this(ForkJoinPool.commonPool(), 1000);
    }

    public InMemoryEventBus(ExecutorService executorService, int maxHistorySize) {
        this.executorService = executorService;
        this.maxHistorySize = maxHistorySize;
    }

    @Override
    public void publish(DomainEvent event) {
        addToHistory(event);
        
        Set<EventHandler> eventHandlers = handlers.get(event.getType());
        if (eventHandlers != null && !eventHandlers.isEmpty()) {
            for (EventHandler handler : eventHandlers) {
                try {
                    handler.handle(event);
                } catch (Exception e) {
                    logger.error("Error handling event {} with handler {}", event, handler, e);
                }
            }
        }
        
        logger.debug("Published event: {}", event);
    }

    @Override
    public CompletableFuture<Void> publishAsync(DomainEvent event) {
        return CompletableFuture.runAsync(() -> publish(event), executorService);
    }

    @Override
    public void subscribe(String eventType, EventHandler handler) {
        handlers.computeIfAbsent(eventType, k -> ConcurrentHashMap.newKeySet()).add(handler);
        logger.debug("Subscribed handler {} to event type: {}", handler, eventType);
    }

    @Override
    public void subscribe(Class<? extends DomainEvent> eventClass, EventHandler handler) {
        String eventType = getEventTypeName(eventClass);
        subscribe(eventType, handler);
    }

    @Override
    public void unsubscribe(String eventType, EventHandler handler) {
        Set<EventHandler> eventHandlers = handlers.get(eventType);
        if (eventHandlers != null) {
            eventHandlers.remove(handler);
            if (eventHandlers.isEmpty()) {
                handlers.remove(eventType);
            }
        }
        logger.debug("Unsubscribed handler {} from event type: {}", handler, eventType);
    }

    @Override
    public List<DomainEvent> getEventHistory(int limit) {
        int size = eventHistory.size();
        int fromIndex = Math.max(0, size - limit);
        return new ArrayList<>(eventHistory.subList(fromIndex, size));
    }

    @Override
    public void shutdown() {
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdown();
            try {
                if (!executorService.awaitTermination(5, TimeUnit.SECONDS)) {
                    executorService.shutdownNow();
                }
            } catch (InterruptedException e) {
                executorService.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }

    private void addToHistory(DomainEvent event) {
        eventHistory.add(event);
        if (eventHistory.size() > maxHistorySize) {
            eventHistory.removeIf(e -> eventHistory.indexOf(e) < eventHistory.size() - maxHistorySize);
        }
    }

    private String getEventTypeName(Class<? extends DomainEvent> eventClass) {
        String className = eventClass.getSimpleName();
        if (className.endsWith("Event")) {
            className = className.substring(0, className.length() - 5);
        }
        
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < className.length(); i++) {
            char c = className.charAt(i);
            if (i > 0 && Character.isUpperCase(c)) {
                result.append('.');
            }
            result.append(Character.toLowerCase(c));
        }
        return result.toString();
    }

    public int getHandlerCount(String eventType) {
        Set<EventHandler> eventHandlers = handlers.get(eventType);
        return eventHandlers != null ? eventHandlers.size() : 0;
    }

    public Set<String> getSubscribedEventTypes() {
        return new HashSet<>(handlers.keySet());
    }
}