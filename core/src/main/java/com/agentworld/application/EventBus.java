package com.agentworld.application;

import com.agentworld.domain.DomainEvent;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface EventBus {
    void publish(DomainEvent event);
    
    CompletableFuture<Void> publishAsync(DomainEvent event);
    
    void subscribe(String eventType, EventHandler handler);
    
    void subscribe(Class<? extends DomainEvent> eventClass, EventHandler handler);
    
    void unsubscribe(String eventType, EventHandler handler);
    
    List<DomainEvent> getEventHistory(int limit);
    
    void shutdown();
}