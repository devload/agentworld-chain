package com.agentworld.cli.commands;

import com.agentworld.application.Chain;
import com.agentworld.application.ChainExecutor;
import com.agentworld.application.ChainStep;
import com.agentworld.domain.Agent;
import org.springframework.stereotype.Component;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Component
@Command(
    name = "chain",
    description = "Execute agent chains",
    mixinStandardHelpOptions = true,
    subcommands = {
        ChainCommand.ReviewCommand.class,
        ChainCommand.ImplementCommand.class,
        ChainCommand.DialogCommand.class,
        ChainCommand.CustomCommand.class,
        ChainCommand.VisualizeCommand.class,
        ChainCommand.ExecuteCommand.class
    }
)
public class ChainCommand implements Runnable {
    
    @Override
    public void run() {
        System.out.println("Chain commands:");
        System.out.println("  review <file>     - Run code review chain");
        System.out.println("  implement <file>  - Run feature implementation chain");
        System.out.println("  dialog            - Run interactive dialog between agents");
        System.out.println("  custom <file>     - Run custom chain from YAML file");
        System.out.println("  visualize <file>  - Visualize chain structure without executing");
        System.out.println("  execute <file>    - Execute chain with real-time visualization");
    }
    
    @Component
    @Command(name = "review", description = "Run code review chain with multiple agents")
    static class ReviewCommand implements Runnable {
        
        @Parameters(index = "0", description = "Code file to review")
        private String codeFile;
        
        @Option(names = {"-o", "--output"}, description = "Output file for results")
        private String outputFile;
        
        @Override
        public void run() {
            try {
                // Read code file
                Path codePath = Paths.get(codeFile);
                if (!Files.exists(codePath)) {
                    System.err.println("File not found: " + codeFile);
                    return;
                }
                
                String code = Files.readString(codePath);
                
                System.out.println("\n=== Starting Code Review Chain ===");
                System.out.println("File: " + codeFile);
                System.out.println("Code length: " + code.length() + " characters\n");
                
                // Create and execute chain
                ChainExecutor executor = new ChainExecutor();
                Chain chain = ChainExecutor.createCodeReviewChain(code);
                
                System.out.println("Chain created with " + chain.getSteps().size() + " steps:");
                for (ChainStep step : chain.getSteps()) {
                    System.out.println("  - " + step.getAgentRole() + ": " + 
                        step.getPrompt().substring(0, Math.min(50, step.getPrompt().length())) + "...");
                }
                
                System.out.println("\n--- Executing Chain ---");
                
                CompletableFuture<Chain> future = executor.execute(chain);
                Chain result = future.join();
                
                System.out.println("\n=== Chain Results ===");
                for (ChainStep step : result.getSteps()) {
                    System.out.println("\n--- " + step.getId() + " (" + step.getAgentRole() + ") ---");
                    System.out.println(step.getResult());
                    System.out.println("\n" + "=".repeat(60));
                }
                
                // Save to file if specified
                if (outputFile != null) {
                    StringBuilder output = new StringBuilder();
                    output.append("# Code Review Chain Results\n\n");
                    output.append("Original file: ").append(codeFile).append("\n\n");
                    
                    for (ChainStep step : result.getSteps()) {
                        output.append("## ").append(step.getId()).append(" - ")
                              .append(step.getAgentRole()).append("\n\n");
                        output.append(step.getResult()).append("\n\n");
                        output.append("---\n\n");
                    }
                    
                    Files.writeString(Paths.get(outputFile), output.toString());
                    System.out.println("\nResults saved to: " + outputFile);
                }
                
                System.out.println("\nChain execution time: " + result.getExecutionTime() + " ms");
                
            } catch (Exception e) {
                System.err.println("Chain execution failed: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
    
    @Component
    @Command(name = "implement", description = "Run feature implementation chain")
    static class ImplementCommand implements Runnable {
        
        @Parameters(index = "0", description = "Requirements file")
        private String requirementsFile;
        
        @Option(names = {"-o", "--output"}, description = "Output directory for generated code")
        private String outputDir = "./generated";
        
        @Override
        public void run() {
            try {
                // Read requirements
                Path reqPath = Paths.get(requirementsFile);
                if (!Files.exists(reqPath)) {
                    System.err.println("File not found: " + requirementsFile);
                    return;
                }
                
                String requirements = Files.readString(reqPath);
                
                System.out.println("\n=== Starting Feature Implementation Chain ===");
                System.out.println("Requirements from: " + requirementsFile);
                
                // Create and execute chain
                ChainExecutor executor = new ChainExecutor();
                Chain chain = ChainExecutor.createFeatureImplementationChain(requirements);
                
                System.out.println("\nChain steps:");
                for (ChainStep step : chain.getSteps()) {
                    System.out.println("  - " + step.getAgentRole());
                }
                
                System.out.println("\n--- Executing Chain ---");
                
                CompletableFuture<Chain> future = executor.execute(chain);
                Chain result = future.join();
                
                // Create output directory
                Path outPath = Paths.get(outputDir);
                Files.createDirectories(outPath);
                
                // Save each step's output
                for (ChainStep step : result.getSteps()) {
                    String fileName = step.getId() + "_" + step.getAgentRole() + ".md";
                    Path stepFile = outPath.resolve(fileName);
                    Files.writeString(stepFile, step.getResult());
                    System.out.println("Saved: " + stepFile);
                }
                
                System.out.println("\n✅ Implementation chain completed!");
                System.out.println("Results saved to: " + outputDir);
                
            } catch (Exception e) {
                System.err.println("Implementation failed: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
    
    @Component
    @Command(name = "dialog", description = "Run interactive dialog between two agents")
    static class DialogCommand implements Runnable {
        
        @Option(names = {"-t", "--topic"}, description = "Discussion topic", required = true)
        private String topic;
        
        @Option(names = {"-r", "--rounds"}, description = "Number of discussion rounds", defaultValue = "3")
        private int rounds;
        
        @Option(names = {"--agent1"}, description = "First agent role", defaultValue = "analyzer")
        private String agent1Role;
        
        @Option(names = {"--agent2"}, description = "Second agent role", defaultValue = "developer")
        private String agent2Role;
        
        @Override
        public void run() {
            try {
                System.out.println("\n=== Starting Agent Dialog ===");
                System.out.println("Topic: " + topic);
                System.out.println("Participants: " + agent1Role + " vs " + agent2Role);
                System.out.println("Rounds: " + rounds);
                
                ChainExecutor executor = new ChainExecutor();
                Chain chain = new Chain("Dialog: " + topic);
                
                // Build dialog chain
                for (int i = 0; i < rounds; i++) {
                    if (i == 0) {
                        // Initial prompts
                        chain.addStep(agent1Role, 
                            "Discuss the following topic from your perspective: " + topic);
                        chain.addStep(agent2Role,
                            "Respond to the above discussion and provide your perspective on: " + topic);
                    } else {
                        // Follow-up rounds
                        chain.addStep(agent1Role,
                            "Respond to the previous point and elaborate further on the topic.");
                        chain.addStep(agent2Role,
                            "Counter or build upon the previous argument with your expertise.");
                    }
                }
                
                System.out.println("\n--- Starting Dialog ---");
                
                CompletableFuture<Chain> future = executor.execute(chain);
                Chain result = future.join();
                
                System.out.println("\n=== Dialog Transcript ===\n");
                
                int stepNum = 0;
                for (ChainStep step : result.getSteps()) {
                    stepNum++;
                    System.out.println("【" + step.getAgentRole().toUpperCase() + "】 Round " + 
                        ((stepNum + 1) / 2));
                    System.out.println(step.getResult());
                    System.out.println("\n" + "-".repeat(60) + "\n");
                }
                
                System.out.println("Dialog completed in " + result.getExecutionTime() + " ms");
                
            } catch (Exception e) {
                System.err.println("Dialog failed: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
    
    @Component
    @Command(name = "custom", description = "Run custom chain from configuration file")
    static class CustomCommand implements Runnable {
        
        @Parameters(index = "0", description = "Chain configuration file (YAML/JSON)")
        private String configFile;
        
        @Option(names = {"-v", "--visualize"}, description = "Show real-time execution visualization")
        private boolean visualize = false;
        
        @Override
        public void run() {
            try {
                System.out.println("\n=== Loading Chain Configuration ===");
                System.out.println("File: " + configFile);
                
                // Check if file exists
                Path configPath = Paths.get(configFile);
                if (!Files.exists(configPath)) {
                    System.err.println("Configuration file not found: " + configFile);
                    return;
                }
                
                System.out.println("File size: " + Files.size(configPath) + " bytes");
                System.out.println("Format: " + (configFile.endsWith(".yaml") || configFile.endsWith(".yml") ? "YAML" : "JSON"));
                System.out.println("Visualization: " + (visualize ? "ENABLED" : "disabled"));
                
                // Load config and show diagram
                com.fasterxml.jackson.databind.ObjectMapper mapper;
                if (configFile.endsWith(".yaml") || configFile.endsWith(".yml")) {
                    mapper = new com.fasterxml.jackson.databind.ObjectMapper(
                        new com.fasterxml.jackson.dataformat.yaml.YAMLFactory());
                } else {
                    mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                }
                
                com.agentworld.application.ChainConfig config = 
                    mapper.readValue(configPath.toFile(), com.agentworld.application.ChainConfig.class);
                
                // Display chain diagram
                System.out.println(com.agentworld.application.ChainVisualizer.visualize(config));
                
                // Create executor
                com.agentworld.application.AdvancedChainExecutor executor = 
                    new com.agentworld.application.AdvancedChainExecutor();
                
                System.out.println("\n--- Starting Chain Execution ---");
                long startTime = System.currentTimeMillis();
                
                // Execute chain with visualization if enabled
                CompletableFuture<Map<String, String>> future = executor.executeFromFile(configFile, visualize);
                Map<String, String> results = future.get(10, TimeUnit.MINUTES);
                
                long endTime = System.currentTimeMillis();
                
                // Display execution flow if visualization was enabled
                if (visualize && executor.getVisualizer() != null) {
                    System.out.println(executor.getVisualizer().generateFlowDiagram());
                    System.out.println(executor.getVisualizer().generateExecutionSummary());
                } else {
                    // Show simple results
                    System.out.println("\n=== Chain Results ===");
                    for (Map.Entry<String, String> entry : results.entrySet()) {
                        System.out.println("\n--- Step: " + entry.getKey() + " ---");
                        String result = entry.getValue();
                        if (result.length() > 500) {
                            System.out.println(result.substring(0, 500) + "...\n[Output truncated]");
                        } else {
                            System.out.println(result);
                        }
                        System.out.println("-".repeat(60));
                    }
                    
                    // Display statistics
                    System.out.println(com.agentworld.application.ChainVisualizer.visualizeStats(
                        results, endTime - startTime));
                }
                
                System.out.println("\n✅ Chain execution completed!");
                
            } catch (Exception e) {
                System.err.println("\n❌ Chain execution failed!");
                System.err.println("Error: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
    
    @Component
    @Command(name = "visualize", description = "Visualize chain structure without executing")
    static class VisualizeCommand implements Runnable {
        
        @Parameters(index = "0", description = "Chain configuration file (YAML/JSON)")
        private String configFile;
        
        @Override
        public void run() {
            try {
                Path configPath = Paths.get(configFile);
                if (!Files.exists(configPath)) {
                    System.err.println("Configuration file not found: " + configFile);
                    return;
                }
                
                // Load configuration
                com.fasterxml.jackson.databind.ObjectMapper mapper;
                if (configFile.endsWith(".yaml") || configFile.endsWith(".yml")) {
                    mapper = new com.fasterxml.jackson.databind.ObjectMapper(
                        new com.fasterxml.jackson.dataformat.yaml.YAMLFactory());
                } else {
                    mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                }
                
                com.agentworld.application.ChainConfig config = 
                    mapper.readValue(configPath.toFile(), com.agentworld.application.ChainConfig.class);
                
                // Display chain diagram
                System.out.println(com.agentworld.application.ChainVisualizer.visualize(config));
                
                // Display step details
                System.out.println("\n═══════════════════════════════════════════════════════════");
                System.out.println("                     STEP DETAILS");
                System.out.println("═══════════════════════════════════════════════════════════");
                
                printStepDetails(config.getSteps(), "");
                
                System.out.println("\n═══════════════════════════════════════════════════════════");
                
            } catch (Exception e) {
                System.err.println("Failed to visualize chain: " + e.getMessage());
                e.printStackTrace();
            }
        }
        
        private void printStepDetails(List<com.agentworld.application.ChainConfig.StepConfig> steps, String indent) {
            if (steps == null) return;
            
            for (com.agentworld.application.ChainConfig.StepConfig step : steps) {
                System.out.println(indent + "▸ " + step.getId() + " [" + step.getType() + "]");
                
                if (step.getAgent() != null) {
                    System.out.println(indent + "  Agent: " + step.getAgent());
                }
                
                if (step.getPrompt() != null) {
                    String prompt = step.getPrompt();
                    if (prompt.length() > 100) {
                        prompt = prompt.substring(0, 97) + "...";
                    }
                    System.out.println(indent + "  Prompt: " + prompt.replace("\n", " "));
                }
                
                if (step.getIterations() != null) {
                    System.out.println(indent + "  Iterations: " + step.getIterations());
                }
                
                if (step.getCondition() != null) {
                    System.out.println(indent + "  Condition: " + step.getCondition());
                }
                
                if (step.getLoopSteps() != null) {
                    System.out.println(indent + "  Loop body:");
                    printStepDetails(step.getLoopSteps(), indent + "    ");
                }
                
                if (step.getThenSteps() != null) {
                    System.out.println(indent + "  Then branch:");
                    printStepDetails(step.getThenSteps(), indent + "    ");
                }
                
                if (step.getElseSteps() != null) {
                    System.out.println(indent + "  Else branch:");
                    printStepDetails(step.getElseSteps(), indent + "    ");
                }
                
                if (step.getParallelSteps() != null) {
                    System.out.println(indent + "  Parallel branches:");
                    printStepDetails(step.getParallelSteps(), indent + "    ");
                }
                
                System.out.println();
            }
        }
    }
    
    @Component
    @Command(name = "execute", description = "Execute chain with real-time visualization")
    static class ExecuteCommand implements Runnable {
        
        @Parameters(index = "0", description = "Chain configuration file (YAML/JSON)")
        private String configFile;
        
        @Option(names = {"-s", "--save"}, description = "Save execution log to file")
        private String saveFile;
        
        @Option(names = {"--no-flow"}, description = "Disable flow diagram")
        private boolean noFlow = false;
        
        @Option(names = {"--no-summary"}, description = "Disable execution summary")
        private boolean noSummary = false;
        
        @Override
        public void run() {
            try {
                System.out.println("\n╔════════════════════════════════════════════════════════════════╗");
                System.out.println("║          CHAIN EXECUTION WITH LIVE VISUALIZATION              ║");
                System.out.println("╚════════════════════════════════════════════════════════════════╝");
                System.out.println("\nConfiguration: " + configFile);
                System.out.println("Flow Diagram: " + (!noFlow ? "ENABLED" : "disabled"));
                System.out.println("Summary: " + (!noSummary ? "ENABLED" : "disabled"));
                
                // Check if file exists
                Path configPath = Paths.get(configFile);
                if (!Files.exists(configPath)) {
                    System.err.println("\n❌ Configuration file not found: " + configFile);
                    return;
                }
                
                // Load config for preview
                com.fasterxml.jackson.databind.ObjectMapper mapper;
                if (configFile.endsWith(".yaml") || configFile.endsWith(".yml")) {
                    mapper = new com.fasterxml.jackson.databind.ObjectMapper(
                        new com.fasterxml.jackson.dataformat.yaml.YAMLFactory());
                } else {
                    mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                }
                
                com.agentworld.application.ChainConfig config = 
                    mapper.readValue(configPath.toFile(), com.agentworld.application.ChainConfig.class);
                
                System.out.println("\n📋 Chain: " + config.getName());
                if (config.getDescription() != null) {
                    System.out.println("📝 Description: " + config.getDescription());
                }
                System.out.println("🔢 Total Steps: " + countSteps(config.getSteps()));
                
                // Show simplified plan
                System.out.println("\n📊 Execution Plan:");
                System.out.println("─".repeat(50));
                printSimplifiedPlan(config.getSteps(), "  ");
                System.out.println("─".repeat(50));
                
                // Confirmation
                System.out.println("\n⚡ Starting execution with real-time visualization...\n");
                Thread.sleep(1000);
                
                // Create executor with visualization
                com.agentworld.application.AdvancedChainExecutor executor = 
                    new com.agentworld.application.AdvancedChainExecutor();
                
                // Execute with visualization enabled
                long startTime = System.currentTimeMillis();
                CompletableFuture<Map<String, String>> future = executor.executeFromFile(configFile, true);
                
                // Show progress while executing
                System.out.println("🔄 Execution in progress...");
                System.out.println("   (This may take several minutes depending on chain complexity)\n");
                
                // Wait for completion
                Map<String, String> results = future.get(30, TimeUnit.MINUTES);
                long endTime = System.currentTimeMillis();
                
                // Get visualizer
                com.agentworld.application.ExecutionVisualizer visualizer = executor.getVisualizer();
                
                if (visualizer != null) {
                    // Show flow diagram
                    if (!noFlow) {
                        System.out.println(visualizer.generateFlowDiagram());
                    }
                    
                    // Show execution summary
                    if (!noSummary) {
                        System.out.println(visualizer.generateExecutionSummary());
                    }
                    
                    // Save to file if requested
                    if (saveFile != null) {
                        StringBuilder log = new StringBuilder();
                        log.append("Chain Execution Log\n");
                        log.append("===================\n\n");
                        log.append("Chain: ").append(config.getName()).append("\n");
                        log.append("Executed: ").append(java.time.LocalDateTime.now()).append("\n");
                        log.append("Duration: ").append(endTime - startTime).append("ms\n\n");
                        
                        log.append(visualizer.generateFlowDiagram());
                        log.append("\n\n");
                        log.append(visualizer.generateExecutionSummary());
                        log.append("\n\n");
                        
                        log.append("Results\n");
                        log.append("=======\n");
                        for (Map.Entry<String, String> entry : results.entrySet()) {
                            log.append("\n### ").append(entry.getKey()).append(" ###\n");
                            log.append(entry.getValue()).append("\n");
                            log.append("-".repeat(60)).append("\n");
                        }
                        
                        Files.writeString(Paths.get(saveFile), log.toString());
                        System.out.println("\n💾 Execution log saved to: " + saveFile);
                    }
                }
                
                // Final status
                System.out.println("\n" + "═".repeat(60));
                System.out.println("✅ CHAIN EXECUTION COMPLETED SUCCESSFULLY");
                System.out.println("⏱️  Total time: " + formatDuration(endTime - startTime));
                System.out.println("📊 Steps executed: " + results.size());
                System.out.println("═".repeat(60));
                
            } catch (Exception e) {
                System.err.println("\n❌ CHAIN EXECUTION FAILED");
                System.err.println("Error: " + e.getMessage());
                e.printStackTrace();
            }
        }
        
        private int countSteps(List<com.agentworld.application.ChainConfig.StepConfig> steps) {
            if (steps == null) return 0;
            int count = 0;
            for (com.agentworld.application.ChainConfig.StepConfig step : steps) {
                count++;
                if (step.getLoopSteps() != null) {
                    count += countSteps(step.getLoopSteps()) * 
                        (step.getIterations() != null ? step.getIterations() : 1);
                }
                if (step.getThenSteps() != null) {
                    count += countSteps(step.getThenSteps());
                }
                if (step.getElseSteps() != null) {
                    count += countSteps(step.getElseSteps());
                }
                if (step.getParallelSteps() != null) {
                    count += countSteps(step.getParallelSteps());
                }
            }
            return count;
        }
        
        private void printSimplifiedPlan(List<com.agentworld.application.ChainConfig.StepConfig> steps, String indent) {
            if (steps == null) return;
            
            for (com.agentworld.application.ChainConfig.StepConfig step : steps) {
                String icon = getTypeIcon(step.getType());
                System.out.println(indent + icon + " " + step.getId());
                
                if (step.getLoopSteps() != null) {
                    System.out.println(indent + "  └─ Loop " + 
                        (step.getIterations() != null ? step.getIterations() + "x" : ""));
                    printSimplifiedPlan(step.getLoopSteps(), indent + "     ");
                }
                if (step.getParallelSteps() != null) {
                    System.out.println(indent + "  └─ Parallel " + step.getParallelSteps().size() + " branches");
                    printSimplifiedPlan(step.getParallelSteps(), indent + "     ");
                }
                if (step.getThenSteps() != null || step.getElseSteps() != null) {
                    System.out.println(indent + "  └─ Condition");
                    if (step.getThenSteps() != null) {
                        printSimplifiedPlan(step.getThenSteps(), indent + "     ");
                    }
                    if (step.getElseSteps() != null) {
                        printSimplifiedPlan(step.getElseSteps(), indent + "     ");
                    }
                }
            }
        }
        
        private String getTypeIcon(String type) {
            switch (type) {
                case "agent": return "👤";
                case "loop": return "🔄";
                case "condition": return "❓";
                case "parallel": return "⚡";
                default: return "▶";
            }
        }
        
        private String formatDuration(long milliseconds) {
            if (milliseconds < 1000) {
                return milliseconds + "ms";
            } else if (milliseconds < 60000) {
                return String.format("%.1fs", milliseconds / 1000.0);
            } else {
                long minutes = milliseconds / 60000;
                long seconds = (milliseconds % 60000) / 1000;
                return String.format("%dm %ds", minutes, seconds);
            }
        }
    }
}