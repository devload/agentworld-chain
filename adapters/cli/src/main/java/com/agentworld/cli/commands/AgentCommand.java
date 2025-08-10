package com.agentworld.cli.commands;

import com.agentworld.application.EventBus;
import com.agentworld.cli.services.AgentService;
import com.agentworld.domain.Agent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import picocli.CommandLine;

import java.util.List;

@Component
@CommandLine.Command(
    name = "agent",
    description = "Manage agents",
    mixinStandardHelpOptions = true,
    subcommands = {
        AgentCommand.ListAgents.class,
        AgentCommand.AddAgent.class,
        AgentCommand.RemoveAgent.class,
        AgentCommand.ConfigAgent.class
    }
)
public class AgentCommand implements Runnable {

    @Autowired
    private AgentService agentService;

    @Override
    public void run() {
        System.out.println("Agent management commands:");
        System.out.println("  ls     - List all agents");
        System.out.println("  add    - Add a new agent");
        System.out.println("  rm     - Remove an agent");
        System.out.println("  cfg    - Configure an agent");
    }

    @Component
    @CommandLine.Command(
        name = "ls",
        description = "List all agents"
    )
    static class ListAgents implements Runnable {

        @Autowired
        private AgentService agentService;

        @CommandLine.Option(
            names = {"--format"},
            description = "Output format: table, json",
            defaultValue = "table"
        )
        private String format;

        @CommandLine.Option(
            names = {"--status"},
            description = "Filter by status: idle, busy, paused, error, offline"
        )
        private String status;

        @Override
        public void run() {
            List<Agent> agents = agentService.listAgents(status);
            
            if (agents.isEmpty()) {
                System.out.println("No agents found");
                return;
            }

            if ("json".equals(format)) {
                printJsonFormat(agents);
            } else {
                printTableFormat(agents);
            }
        }

        private void printTableFormat(List<Agent> agents) {
            System.out.printf("%-12s %-20s %-12s %-10s %-15s%n", 
                            "ID", "NAME", "ROLE", "STATUS", "MODEL");
            System.out.println("─".repeat(80));
            
            for (Agent agent : agents) {
                System.out.printf("%-12s %-20s %-12s %-10s %-15s%n",
                                agent.getId().substring(0, Math.min(12, agent.getId().length())),
                                agent.getName(),
                                agent.getRole(),
                                agent.getStatus(),
                                agent.getPolicy().modelName());
            }
            
            System.out.printf("%nTotal: %d agents%n", agents.size());
        }

        private void printJsonFormat(List<Agent> agents) {
            // JSON 출력 구현 (간단한 형태)
            System.out.println("[");
            for (int i = 0; i < agents.size(); i++) {
                Agent agent = agents.get(i);
                System.out.printf("  {\"id\": \"%s\", \"name\": \"%s\", \"role\": \"%s\", \"status\": \"%s\"}",
                                agent.getId(), agent.getName(), agent.getRole(), agent.getStatus());
                if (i < agents.size() - 1) {
                    System.out.println(",");
                } else {
                    System.out.println();
                }
            }
            System.out.println("]");
        }
    }

    @Component
    @CommandLine.Command(
        name = "add",
        description = "Add a new agent"
    )
    static class AddAgent implements Runnable {

        @Autowired
        private AgentService agentService;

        @CommandLine.Parameters(index = "0", description = "Agent name")
        private String name;

        @CommandLine.Option(
            names = {"--role"},
            description = "Agent role",
            required = true
        )
        private String role;

        @CommandLine.Option(
            names = {"--model"},
            description = "AI model to use",
            defaultValue = "gpt-4o-mini"
        )
        private String model;

        @CommandLine.Option(
            names = {"--skills"},
            description = "Comma-separated list of skills",
            split = ","
        )
        private List<String> skills;

        @CommandLine.Option(
            names = {"--tools"},
            description = "Comma-separated list of tools",
            split = ","
        )
        private List<String> tools;

        @Override
        public void run() {
            try {
                Agent agent = agentService.createAgent(name, role, model, skills, tools);
                System.out.printf("✓ Agent created successfully: %s (%s)%n", 
                                agent.getName(), agent.getId());
            } catch (Exception e) {
                System.err.printf("Error creating agent: %s%n", e.getMessage());
                System.exit(1);
            }
        }
    }

    @Component
    @CommandLine.Command(
        name = "rm",
        description = "Remove an agent"
    )
    static class RemoveAgent implements Runnable {

        @Autowired
        private AgentService agentService;

        @CommandLine.Parameters(index = "0", description = "Agent ID or name")
        private String agentIdentifier;

        @CommandLine.Option(
            names = {"--force"},
            description = "Force removal without confirmation"
        )
        private boolean force;

        @Override
        public void run() {
            try {
                if (!force) {
                    System.out.printf("Remove agent '%s'? (y/N): ", agentIdentifier);
                    String response = System.console() != null ? 
                        System.console().readLine() : "n";
                    if (!"y".equalsIgnoreCase(response.trim())) {
                        System.out.println("Cancelled");
                        return;
                    }
                }
                
                boolean removed = agentService.removeAgent(agentIdentifier);
                if (removed) {
                    System.out.printf("✓ Agent '%s' removed successfully%n", agentIdentifier);
                } else {
                    System.out.printf("Agent '%s' not found%n", agentIdentifier);
                    System.exit(1);
                }
            } catch (Exception e) {
                System.err.printf("Error removing agent: %s%n", e.getMessage());
                System.exit(1);
            }
        }
    }

    @Component
    @CommandLine.Command(
        name = "cfg",
        description = "Configure agent settings"
    )
    static class ConfigAgent implements Runnable {

        @Autowired
        private AgentService agentService;

        @CommandLine.Parameters(index = "0", description = "Agent ID or name")
        private String agentIdentifier;

        @CommandLine.Option(
            names = {"--budget"},
            description = "Set budget in USD"
        )
        private Double budget;

        @CommandLine.Option(
            names = {"--model"},
            description = "Change AI model"
        )
        private String model;

        @CommandLine.Option(
            names = {"--concurrency"},
            description = "Set max concurrency"
        )
        private Integer concurrency;

        @Override
        public void run() {
            try {
                boolean updated = agentService.configureAgent(agentIdentifier, budget, model, concurrency);
                if (updated) {
                    System.out.printf("✓ Agent '%s' configuration updated%n", agentIdentifier);
                } else {
                    System.out.printf("Agent '%s' not found%n", agentIdentifier);
                    System.exit(1);
                }
            } catch (Exception e) {
                System.err.printf("Error configuring agent: %s%n", e.getMessage());
                System.exit(1);
            }
        }
    }
}