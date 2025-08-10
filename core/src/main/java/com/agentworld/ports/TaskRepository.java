package com.agentworld.ports;

import com.agentworld.domain.Task;
import com.agentworld.domain.TaskStatus;
import com.agentworld.domain.TaskType;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TaskRepository {
    Task save(Task task);
    
    Optional<Task> findById(String id);
    
    List<Task> findAll();
    
    List<Task> findByStatus(TaskStatus status);
    
    List<Task> findByType(TaskType type);
    
    List<Task> findByOwnerId(String ownerId);
    
    List<Task> findByAssignedAgentId(String agentId);
    
    List<Task> findByDeadlineBefore(LocalDateTime deadline);
    
    boolean deleteById(String id);
    
    long count();
    
    long countByStatus(TaskStatus status);
}