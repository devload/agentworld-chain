package com.agentworld.storage.adapters;

import com.agentworld.domain.Task;
import com.agentworld.domain.TaskStatus;
import com.agentworld.domain.TaskType;
import com.agentworld.ports.TaskRepository;
import com.agentworld.storage.entities.TaskEntity;
import com.agentworld.storage.repositories.JpaTaskRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class H2TaskRepository implements TaskRepository {
    
    private final JpaTaskRepository jpaRepository;
    
    public H2TaskRepository(JpaTaskRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }
    
    @Override
    public Task save(Task task) {
        TaskEntity entity = new TaskEntity(task);
        TaskEntity saved = jpaRepository.save(entity);
        return saved.toDomainObject();
    }
    
    @Override
    public Optional<Task> findById(String id) {
        return jpaRepository.findById(id)
                .map(TaskEntity::toDomainObject);
    }
    
    @Override
    public List<Task> findAll() {
        return jpaRepository.findAll().stream()
                .map(TaskEntity::toDomainObject)
                .collect(Collectors.toList());
    }
    
    @Override
    public List<Task> findByStatus(TaskStatus status) {
        return jpaRepository.findByStatus(status).stream()
                .map(TaskEntity::toDomainObject)
                .collect(Collectors.toList());
    }
    
    @Override
    public List<Task> findByType(TaskType type) {
        return jpaRepository.findByType(type).stream()
                .map(TaskEntity::toDomainObject)
                .collect(Collectors.toList());
    }
    
    @Override
    public List<Task> findByOwnerId(String ownerId) {
        return jpaRepository.findByOwnerId(ownerId).stream()
                .map(TaskEntity::toDomainObject)
                .collect(Collectors.toList());
    }
    
    @Override
    public List<Task> findByAssignedAgentId(String agentId) {
        return jpaRepository.findByAssignedAgentId(agentId).stream()
                .map(TaskEntity::toDomainObject)
                .collect(Collectors.toList());
    }
    
    @Override
    public List<Task> findByDeadlineBefore(LocalDateTime deadline) {
        return jpaRepository.findByDeadlineBefore(deadline).stream()
                .map(TaskEntity::toDomainObject)
                .collect(Collectors.toList());
    }
    
    @Override
    public boolean deleteById(String id) {
        if (jpaRepository.existsById(id)) {
            jpaRepository.deleteById(id);
            return true;
        }
        return false;
    }
    
    @Override
    public long count() {
        return jpaRepository.count();
    }
    
    @Override
    public long countByStatus(TaskStatus status) {
        return jpaRepository.countByStatus(status);
    }
}