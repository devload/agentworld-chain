package com.agentworld.cli.config;

import com.agentworld.application.EventBus;
import com.agentworld.application.InMemoryEventBus;
import com.agentworld.cli.services.AgentService;
import com.agentworld.cli.services.TaskService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CliConfiguration {

    @Bean
    public EventBus eventBus() {
        return new InMemoryEventBus();
    }

    @Bean
    public CommandLineRunner initSampleData(AgentService agentService, TaskService taskService) {
        return args -> {
            // 샘플 데이터 추가 (개발/테스트용)
            agentService.addSampleAgents();
            taskService.addSampleTasks();
        };
    }
}