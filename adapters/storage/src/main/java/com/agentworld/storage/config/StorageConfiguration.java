package com.agentworld.storage.config;

import com.agentworld.application.EventBus;
import com.agentworld.application.InMemoryEventBus;
import com.agentworld.ports.AgentRepository;
import com.agentworld.ports.EventStore;
import com.agentworld.ports.TaskRepository;
import com.agentworld.storage.adapters.H2AgentRepository;
import com.agentworld.storage.adapters.H2TaskRepository;
import com.agentworld.storage.adapters.JsonEventStore;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@EnableJpaRepositories(basePackages = "com.agentworld.storage.repositories")
@EntityScan(basePackages = "com.agentworld.storage.entities")
public class StorageConfiguration {

    @Bean
    public EventBus eventBus() {
        return new InMemoryEventBus();
    }
    
    // Port implementations are auto-wired through @Component annotations
    // AgentRepository -> H2AgentRepository
    // TaskRepository -> H2TaskRepository  
    // EventStore -> JsonEventStore
}