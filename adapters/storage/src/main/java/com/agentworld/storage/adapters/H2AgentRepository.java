package com.agentworld.storage.adapters;

import com.agentworld.domain.Agent;
import com.agentworld.domain.AgentStatus;
import com.agentworld.ports.AgentRepository;
import com.agentworld.storage.entities.AgentEntity;
import com.agentworld.storage.repositories.JpaAgentRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class H2AgentRepository implements AgentRepository {
    
    private final JpaAgentRepository jpaRepository;
    
    public H2AgentRepository(JpaAgentRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }
    
    @Override
    public Agent save(Agent agent) {
        AgentEntity entity = new AgentEntity(agent);
        AgentEntity saved = jpaRepository.save(entity);
        return saved.toDomainObject();
    }
    
    @Override
    public Optional<Agent> findById(String id) {
        return jpaRepository.findById(id)
                .map(AgentEntity::toDomainObject);
    }
    
    @Override
    public Optional<Agent> findByName(String name) {
        return jpaRepository.findByName(name)
                .map(AgentEntity::toDomainObject);
    }
    
    @Override
    public List<Agent> findAll() {
        return jpaRepository.findAll().stream()
                .map(AgentEntity::toDomainObject)
                .collect(Collectors.toList());
    }
    
    @Override
    public List<Agent> findByStatus(AgentStatus status) {
        return jpaRepository.findByStatus(status).stream()
                .map(AgentEntity::toDomainObject)
                .collect(Collectors.toList());
    }
    
    @Override
    public List<Agent> findByRole(String role) {
        return jpaRepository.findByRole(role).stream()
                .map(AgentEntity::toDomainObject)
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
}