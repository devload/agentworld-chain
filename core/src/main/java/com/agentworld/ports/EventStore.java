package com.agentworld.ports;

import com.agentworld.domain.DomainEvent;

import java.time.LocalDateTime;
import java.util.List;

public interface EventStore {
    void store(DomainEvent event);
    
    void store(List<DomainEvent> events);
    
    List<DomainEvent> findByType(String eventType);
    
    List<DomainEvent> findByCorrelationId(String correlationId);
    
    List<DomainEvent> findByTimestampBetween(LocalDateTime start, LocalDateTime end);
    
    List<DomainEvent> findByTag(String key, String value);
    
    List<DomainEvent> findRecent(int limit);
    
    List<DomainEvent> findAll();
    
    long count();
}