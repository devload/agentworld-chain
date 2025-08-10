package com.agentworld.storage.adapters;

import com.agentworld.domain.DomainEvent;
import com.agentworld.ports.EventStore;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.stream.Collectors;

@Component
public class JsonEventStore implements EventStore {
    
    private static final Logger logger = LoggerFactory.getLogger(JsonEventStore.class);
    private final ObjectMapper objectMapper;
    private final Path eventLogPath;
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    
    public JsonEventStore(@Value("${agentworld.event-log-path:./logs/events.jsonl}") String eventLogPath) {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.eventLogPath = Paths.get(eventLogPath);
        
        // 디렉토리 생성
        try {
            Files.createDirectories(this.eventLogPath.getParent());
        } catch (IOException e) {
            logger.error("Failed to create event log directory", e);
        }
    }
    
    @Override
    public void store(DomainEvent event) {
        lock.writeLock().lock();
        try {
            String json = objectMapper.writeValueAsString(new EventWrapper(event));
            Files.writeString(eventLogPath, json + "\n", 
                            StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            logger.debug("Stored event: {}", event.getId());
        } catch (IOException e) {
            logger.error("Failed to store event: {}", event.getId(), e);
            throw new RuntimeException("Failed to store event", e);
        } finally {
            lock.writeLock().unlock();
        }
    }
    
    @Override
    public void store(List<DomainEvent> events) {
        lock.writeLock().lock();
        try {
            StringBuilder batch = new StringBuilder();
            for (DomainEvent event : events) {
                String json = objectMapper.writeValueAsString(new EventWrapper(event));
                batch.append(json).append("\n");
            }
            Files.writeString(eventLogPath, batch.toString(),
                            StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            logger.debug("Stored {} events in batch", events.size());
        } catch (IOException e) {
            logger.error("Failed to store event batch", e);
            throw new RuntimeException("Failed to store events", e);
        } finally {
            lock.writeLock().unlock();
        }
    }
    
    @Override
    public List<DomainEvent> findByType(String eventType) {
        return findAll().stream()
                .filter(event -> event.getType().equals(eventType))
                .collect(Collectors.toList());
    }
    
    @Override
    public List<DomainEvent> findByCorrelationId(String correlationId) {
        return findAll().stream()
                .filter(event -> event.getCorrelationId().equals(correlationId))
                .collect(Collectors.toList());
    }
    
    @Override
    public List<DomainEvent> findByTimestampBetween(LocalDateTime start, LocalDateTime end) {
        return findAll().stream()
                .filter(event -> !event.getTimestamp().isBefore(start) && 
                               !event.getTimestamp().isAfter(end))
                .collect(Collectors.toList());
    }
    
    @Override
    public List<DomainEvent> findByTag(String key, String value) {
        return findAll().stream()
                .filter(event -> value.equals(event.getTags().get(key)))
                .collect(Collectors.toList());
    }
    
    @Override
    public List<DomainEvent> findRecent(int limit) {
        List<DomainEvent> all = findAll();
        int startIndex = Math.max(0, all.size() - limit);
        return all.subList(startIndex, all.size());
    }
    
    @Override
    public List<DomainEvent> findAll() {
        lock.readLock().lock();
        try {
            if (!Files.exists(eventLogPath)) {
                return new ArrayList<>();
            }
            
            List<DomainEvent> events = new ArrayList<>();
            try (BufferedReader reader = Files.newBufferedReader(eventLogPath)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (!line.trim().isEmpty()) {
                        try {
                            EventWrapper wrapper = objectMapper.readValue(line, EventWrapper.class);
                            events.add(wrapper.toDomainEvent());
                        } catch (Exception e) {
                            logger.warn("Failed to deserialize event from line: {}", line, e);
                        }
                    }
                }
            }
            return events;
        } catch (IOException e) {
            logger.error("Failed to read events from log", e);
            return new ArrayList<>();
        } finally {
            lock.readLock().unlock();
        }
    }
    
    @Override
    public long count() {
        lock.readLock().lock();
        try {
            if (!Files.exists(eventLogPath)) {
                return 0;
            }
            return Files.lines(eventLogPath)
                    .filter(line -> !line.trim().isEmpty())
                    .count();
        } catch (IOException e) {
            logger.error("Failed to count events", e);
            return 0;
        } finally {
            lock.readLock().unlock();
        }
    }
    
    // Wrapper class for serialization
    public static class EventWrapper {
        private String id;
        private String type;
        private LocalDateTime timestamp;
        private String correlationId;
        private java.util.Map<String, String> tags;
        private String className;
        private java.util.Map<String, Object> payload;
        
        protected EventWrapper() {}
        
        public EventWrapper(DomainEvent event) {
            this.id = event.getId();
            this.type = event.getType();
            this.timestamp = event.getTimestamp();
            this.correlationId = event.getCorrelationId();
            this.tags = event.getTags();
            this.className = event.getClass().getName();
            
            // 간단한 페이로드 추출 (실제 구현에서는 더 정교하게)
            this.payload = new java.util.HashMap<>();
            this.payload.put("eventData", event.toString());
        }
        
        public DomainEvent toDomainEvent() {
            // 실제 구현에서는 className을 기반으로 적절한 이벤트 타입으로 복원
            // 여기서는 간단한 구현
            return new GenericDomainEvent(id, type, timestamp, correlationId, tags);
        }
        
        // Getters and setters
        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
        
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        
        public LocalDateTime getTimestamp() { return timestamp; }
        public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
        
        public String getCorrelationId() { return correlationId; }
        public void setCorrelationId(String correlationId) { this.correlationId = correlationId; }
        
        public java.util.Map<String, String> getTags() { return tags; }
        public void setTags(java.util.Map<String, String> tags) { this.tags = tags; }
        
        public String getClassName() { return className; }
        public void setClassName(String className) { this.className = className; }
        
        public java.util.Map<String, Object> getPayload() { return payload; }
        public void setPayload(java.util.Map<String, Object> payload) { this.payload = payload; }
    }
    
    // Generic domain event for deserialization
    private static class GenericDomainEvent extends DomainEvent {
        public GenericDomainEvent(String id, String type, LocalDateTime timestamp, 
                                String correlationId, java.util.Map<String, String> tags) {
            super(type, correlationId);
            try {
                var idField = DomainEvent.class.getDeclaredField("id");
                idField.setAccessible(true);
                idField.set(this, id);
                
                var timestampField = DomainEvent.class.getDeclaredField("timestamp");
                timestampField.setAccessible(true);
                timestampField.set(this, timestamp);
                
                var tagsField = DomainEvent.class.getDeclaredField("tags");
                tagsField.setAccessible(true);
                tagsField.set(this, tags);
            } catch (Exception e) {
                throw new RuntimeException("Failed to create generic domain event", e);
            }
        }
    }
}