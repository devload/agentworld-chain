package com.agentworld.cli.commands;

import org.springframework.stereotype.Component;
import picocli.CommandLine;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Component
@CommandLine.Command(
    name = "init",
    description = "Initialize a new AgentWorld project",
    mixinStandardHelpOptions = true
)
public class InitCommand implements Runnable {

    @CommandLine.Option(
        names = {"-d", "--directory"},
        description = "Project directory (default: current directory)",
        defaultValue = "."
    )
    private String directory;

    @CommandLine.Option(
        names = {"--force"},
        description = "Overwrite existing configuration files"
    )
    private boolean force;

    @Override
    public void run() {
        try {
            Path projectPath = Paths.get(directory).toAbsolutePath();
            System.out.printf("Initializing AgentWorld project in: %s%n", projectPath);

            createDirectoryStructure(projectPath);
            createConfigFiles(projectPath);
            
            System.out.println("✓ Project initialized successfully!");
            System.out.println("✓ Created configuration files:");
            System.out.println("  - agents.yaml");
            System.out.println("  - flows.yaml");
            System.out.println("  - config.yaml");
            
        } catch (IOException e) {
            System.err.printf("Error initializing project: %s%n", e.getMessage());
            System.exit(1);
        }
    }

    private void createDirectoryStructure(Path projectPath) throws IOException {
        Files.createDirectories(projectPath);
        Files.createDirectories(projectPath.resolve(".agentworld"));
        Files.createDirectories(projectPath.resolve("data"));
        Files.createDirectories(projectPath.resolve("logs"));
    }

    private void createConfigFiles(Path projectPath) throws IOException {
        createAgentsConfig(projectPath);
        createFlowsConfig(projectPath);
        createMainConfig(projectPath);
    }

    private void createAgentsConfig(Path projectPath) throws IOException {
        Path agentsFile = projectPath.resolve("agents.yaml");
        if (!agentsFile.toFile().exists() || force) {
            String content = """
                agents:
                  - id: research_bot
                    name: "Research Assistant"
                    role: researcher
                    model: openai:gpt-4o-mini
                    skills:
                      - research
                      - analysis
                      - summarization
                    tools:
                      - web_search
                      - summarize
                    policy:
                      max_concurrency: 2
                      budget_usd: 5.0
                      max_tokens: 4000
                      enable_caching: true
                      retry_attempts: 3
                      
                  - id: writer_bot
                    name: "Content Writer"
                    role: writer
                    model: anthropic:sonnet
                    skills:
                      - writing
                      - editing
                      - content_creation
                    tools:
                      - style_guide
                      - grammar_check
                    policy:
                      max_concurrency: 1
                      budget_usd: 10.0
                      max_tokens: 8000
                      enable_caching: true
                      retry_attempts: 3
                """;
            Files.writeString(agentsFile, content);
        }
    }

    private void createFlowsConfig(Path projectPath) throws IOException {
        Path flowsFile = projectPath.resolve("flows.yaml");
        if (!flowsFile.toFile().exists() || force) {
            String content = """
                flows:
                  content_blog:
                    description: "Create a blog post from research to publication"
                    steps:
                      - name: research
                        assign: research_bot
                        task:
                          type: research
                          goal: "Research the given topic thoroughly"
                          constraints:
                            - "max_cost: $2"
                            - "timeout: 15min"
                      - name: outline
                        assign: writer_bot
                        task:
                          type: write
                          goal: "Create an outline based on research"
                          constraints:
                            - "max_cost: $3"
                            - "timeout: 10min"
                      - name: draft
                        assign: writer_bot
                        task:
                          type: write
                          goal: "Write full blog post from outline"
                          constraints:
                            - "max_cost: $5"
                            - "timeout: 20min"
                            
                  bug_triage:
                    description: "Analyze and categorize bug reports"
                    steps:
                      - name: analyze
                        assign: research_bot
                        task:
                          type: analyze
                          goal: "Analyze bug report and gather context"
                          constraints:
                            - "max_cost: $1"
                            - "timeout: 5min"
                """;
            Files.writeString(flowsFile, content);
        }
    }

    private void createMainConfig(Path projectPath) throws IOException {
        Path configFile = projectPath.resolve("config.yaml");
        if (!configFile.toFile().exists() || force) {
            String content = """
                agentworld:
                  version: "1.0.0"
                  
                  storage:
                    type: local
                    database_url: "jdbc:h2:./data/agentworld"
                    event_log_path: "./logs/events.jsonl"
                    
                  cost:
                    global_budget_usd: 50.0
                    alert_threshold_pct: 80
                    
                  scheduler:
                    max_concurrent_runs: 5
                    queue_size: 100
                    
                  logging:
                    level: info
                    console: true
                    file: "./logs/agentworld.log"
                """;
            Files.writeString(configFile, content);
        }
    }
}