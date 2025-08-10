package com.agentworld.ports;

import com.agentworld.domain.Agent;
import com.agentworld.domain.AgentStatus;

import java.util.List;
import java.util.Optional;

public interface AgentRepository {
    Agent save(Agent agent);
    
    Optional<Agent> findById(String id);
    
    Optional<Agent> findByName(String name);
    
    List<Agent> findAll();
    
    List<Agent> findByStatus(AgentStatus status);
    
    List<Agent> findByRole(String role);
    
    boolean deleteById(String id);
    
    long count();
}