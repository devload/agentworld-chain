package com.agentworld.storage.repositories;

import com.agentworld.storage.entities.TaskEntity;
import com.agentworld.domain.TaskStatus;
import com.agentworld.domain.TaskType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface JpaTaskRepository extends JpaRepository<TaskEntity, String> {
    
    List<TaskEntity> findByStatus(TaskStatus status);
    
    List<TaskEntity> findByType(TaskType type);
    
    List<TaskEntity> findByOwnerId(String ownerId);
    
    List<TaskEntity> findByAssignedAgentId(String agentId);
    
    List<TaskEntity> findByDeadlineBefore(LocalDateTime deadline);
    
    @Query("SELECT COUNT(t) FROM TaskEntity t WHERE t.status = :status")
    long countByStatus(@Param("status") TaskStatus status);
    
    @Query("SELECT t FROM TaskEntity t WHERE t.ownerId = :ownerId AND t.status = :status")
    List<TaskEntity> findByOwnerIdAndStatus(@Param("ownerId") String ownerId, @Param("status") TaskStatus status);
    
    @Query("SELECT t FROM TaskEntity t WHERE t.assignedAgentId = :agentId AND t.status IN :statuses")
    List<TaskEntity> findByAssignedAgentIdAndStatusIn(@Param("agentId") String agentId, @Param("statuses") List<TaskStatus> statuses);
}