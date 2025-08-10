package com.agentworld.storage.repositories;

import com.agentworld.storage.entities.AgentEntity;
import com.agentworld.domain.AgentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface JpaAgentRepository extends JpaRepository<AgentEntity, String> {
    
    Optional<AgentEntity> findByName(String name);
    
    List<AgentEntity> findByStatus(AgentStatus status);
    
    List<AgentEntity> findByRole(String role);
    
    @Query("SELECT a FROM AgentEntity a WHERE a.role = :role AND a.status = :status")
    List<AgentEntity> findByRoleAndStatus(@Param("role") String role, @Param("status") AgentStatus status);
    
    @Query("SELECT COUNT(a) FROM AgentEntity a WHERE a.status = :status")
    long countByStatus(@Param("status") AgentStatus status);
}