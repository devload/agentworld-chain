package com.agentworld.application;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Visualizes chain configurations as ASCII diagrams
 */
public class ChainVisualizer {
    
    private static final String INDENT = "  ";
    private static final String VERTICAL = "│";
    private static final String HORIZONTAL = "─";
    private static final String CORNER = "└";
    private static final String BRANCH = "├";
    private static final String CROSS = "┼";
    
    /**
     * Generate a visual representation of the chain
     */
    public static String visualize(ChainConfig config) {
        StringBuilder sb = new StringBuilder();
        
        // Header
        sb.append("\n");
        sb.append("╔════════════════════════════════════════════════════════════════╗\n");
        sb.append("║  Chain: ").append(padRight(config.getName(), 54)).append("║\n");
        sb.append("╚════════════════════════════════════════════════════════════════╝\n");
        sb.append("\n");
        
        if (config.getDescription() != null) {
            sb.append("Description: ").append(config.getDescription()).append("\n\n");
        }
        
        // Flow diagram
        sb.append("┌─────────┐\n");
        sb.append("│  START  │\n");
        sb.append("└────┬────┘\n");
        sb.append("     │\n");
        
        // Process steps
        visualizeSteps(config.getSteps(), sb, 0, new HashSet<>());
        
        sb.append("     │\n");
        sb.append("┌────▼────┐\n");
        sb.append("│   END   │\n");
        sb.append("└─────────┘\n");
        
        return sb.toString();
    }
    
    /**
     * Visualize a list of steps
     */
    private static void visualizeSteps(List<ChainConfig.StepConfig> steps, 
                                       StringBuilder sb, 
                                       int indent,
                                       Set<String> processedIds) {
        if (steps == null) return;
        
        for (int i = 0; i < steps.size(); i++) {
            ChainConfig.StepConfig step = steps.get(i);
            boolean isLast = (i == steps.size() - 1);
            
            // Skip if already processed (avoid infinite loops)
            if (processedIds.contains(step.getId())) {
                appendIndent(sb, indent);
                sb.append("     │\n");
                appendIndent(sb, indent);
                sb.append("     ↻ [Loop back to: ").append(step.getId()).append("]\n");
                continue;
            }
            processedIds.add(step.getId());
            
            visualizeStep(step, sb, indent, isLast, processedIds);
            
            if (!isLast) {
                appendIndent(sb, indent);
                sb.append("     │\n");
            }
        }
    }
    
    /**
     * Visualize a single step based on its type
     */
    private static void visualizeStep(ChainConfig.StepConfig step, 
                                      StringBuilder sb, 
                                      int indent,
                                      boolean isLast,
                                      Set<String> processedIds) {
        switch (step.getType()) {
            case "agent":
                visualizeAgentStep(step, sb, indent);
                break;
            case "loop":
                visualizeLoopStep(step, sb, indent, processedIds);
                break;
            case "condition":
                visualizeConditionStep(step, sb, indent, processedIds);
                break;
            case "parallel":
                visualizeParallelStep(step, sb, indent, processedIds);
                break;
            default:
                visualizeDefaultStep(step, sb, indent);
        }
    }
    
    /**
     * Visualize an agent step
     */
    private static void visualizeAgentStep(ChainConfig.StepConfig step, 
                                           StringBuilder sb, 
                                           int indent) {
        String agentIcon = getAgentIcon(step.getAgent());
        String stepLabel = String.format("%s [%s]", step.getId(), step.getAgent());
        
        appendIndent(sb, indent);
        sb.append("┌────▼────────────────────────┐\n");
        appendIndent(sb, indent);
        sb.append("│ ").append(agentIcon).append(" ")
          .append(padRight(stepLabel, 26)).append("│\n");
        
        if (step.getInputFrom() != null) {
            appendIndent(sb, indent);
            sb.append("│  ← input from: ")
              .append(padRight(step.getInputFrom(), 12)).append("│\n");
        }
        
        appendIndent(sb, indent);
        sb.append("└─────────────────────────────┘\n");
    }
    
    /**
     * Visualize a loop step
     */
    private static void visualizeLoopStep(ChainConfig.StepConfig step, 
                                          StringBuilder sb, 
                                          int indent,
                                          Set<String> processedIds) {
        appendIndent(sb, indent);
        sb.append("┌────▼────────────────────────┐\n");
        appendIndent(sb, indent);
        sb.append("│ 🔄 LOOP: ").append(padRight(step.getId(), 18)).append("│\n");
        
        if (step.getIterations() != null) {
            appendIndent(sb, indent);
            sb.append("│   iterations: ").append(padRight(String.valueOf(step.getIterations()), 13))
              .append("│\n");
        }
        
        if (step.getUntil() != null) {
            String until = step.getUntil();
            if (until.length() > 20) until = until.substring(0, 17) + "...";
            appendIndent(sb, indent);
            sb.append("│   until: ").append(padRight(until, 18)).append("│\n");
        }
        
        appendIndent(sb, indent);
        sb.append("└────┬────────────────────────┘\n");
        appendIndent(sb, indent);
        sb.append("     │\n");
        appendIndent(sb, indent);
        sb.append("     ├─╮ [Loop Body]\n");
        
        // Visualize loop steps with increased indent
        if (step.getLoopSteps() != null) {
            visualizeSteps(step.getLoopSteps(), sb, indent + 1, new HashSet<>(processedIds));
        }
        
        appendIndent(sb, indent);
        sb.append("     ├─╯ [End Loop]\n");
    }
    
    /**
     * Visualize a condition step
     */
    private static void visualizeConditionStep(ChainConfig.StepConfig step, 
                                               StringBuilder sb, 
                                               int indent,
                                               Set<String> processedIds) {
        String condition = step.getCondition();
        if (condition != null && condition.length() > 20) {
            condition = condition.substring(0, 17) + "...";
        }
        
        appendIndent(sb, indent);
        sb.append("┌────▼────────────────────────┐\n");
        appendIndent(sb, indent);
        sb.append("│ ❓ IF: ").append(padRight(condition, 20)).append("│\n");
        appendIndent(sb, indent);
        sb.append("└────┬────────────────────────┘\n");
        appendIndent(sb, indent);
        sb.append("     │\n");
        
        // Then branch
        if (step.getThenSteps() != null && !step.getThenSteps().isEmpty()) {
            appendIndent(sb, indent);
            sb.append("     ├─✓─╮ [THEN]\n");
            visualizeSteps(step.getThenSteps(), sb, indent + 2, new HashSet<>(processedIds));
            appendIndent(sb, indent);
            sb.append("     │    ╰─────╮\n");
        }
        
        // Else branch
        if (step.getElseSteps() != null && !step.getElseSteps().isEmpty()) {
            appendIndent(sb, indent);
            sb.append("     ├─✗─╮ [ELSE]\n");
            visualizeSteps(step.getElseSteps(), sb, indent + 2, new HashSet<>(processedIds));
            appendIndent(sb, indent);
            sb.append("     │    ╰─────╮\n");
        }
        
        appendIndent(sb, indent);
        sb.append("     ├───────────╯\n");
    }
    
    /**
     * Visualize parallel steps
     */
    private static void visualizeParallelStep(ChainConfig.StepConfig step, 
                                              StringBuilder sb, 
                                              int indent,
                                              Set<String> processedIds) {
        appendIndent(sb, indent);
        sb.append("┌────▼────────────────────────┐\n");
        appendIndent(sb, indent);
        sb.append("│ ⚡ PARALLEL: ").append(padRight(step.getId(), 14)).append("│\n");
        
        if (step.getMergeStrategy() != null) {
            appendIndent(sb, indent);
            sb.append("│   merge: ").append(padRight(step.getMergeStrategy(), 18)).append("│\n");
        }
        
        appendIndent(sb, indent);
        sb.append("└────┬────────────────────────┘\n");
        appendIndent(sb, indent);
        sb.append("     │\n");
        
        if (step.getParallelSteps() != null) {
            int numParallel = step.getParallelSteps().size();
            
            for (int i = 0; i < numParallel; i++) {
                ChainConfig.StepConfig pStep = step.getParallelSteps().get(i);
                
                appendIndent(sb, indent);
                if (i == 0) {
                    sb.append("     ├──┬");
                } else if (i == numParallel - 1) {
                    sb.append("     │  └");
                } else {
                    sb.append("     │  ├");
                }
                
                sb.append("─╮ [Branch ").append(i + 1).append("]\n");
                
                List<ChainConfig.StepConfig> singleStep = Arrays.asList(pStep);
                visualizeSteps(singleStep, sb, indent + 2, new HashSet<>(processedIds));
            }
            
            appendIndent(sb, indent);
            sb.append("     ├──────╯ [Merge]\n");
        }
    }
    
    /**
     * Visualize a default/unknown step type
     */
    private static void visualizeDefaultStep(ChainConfig.StepConfig step, 
                                             StringBuilder sb, 
                                             int indent) {
        appendIndent(sb, indent);
        sb.append("┌────▼────────────────────────┐\n");
        appendIndent(sb, indent);
        sb.append("│ ? ").append(padRight(step.getId(), 25)).append("│\n");
        appendIndent(sb, indent);
        sb.append("└─────────────────────────────┘\n");
    }
    
    /**
     * Get icon for agent role
     */
    private static String getAgentIcon(String role) {
        if (role == null) return "👤";
        
        switch (role.toLowerCase()) {
            case "architect": return "🏗️";
            case "developer": return "💻";
            case "analyzer": return "🔍";
            case "tester": return "🧪";
            case "reviewer": return "👁️";
            case "documenter": return "📝";
            default: return "👤";
        }
    }
    
    /**
     * Helper to add indentation
     */
    private static void appendIndent(StringBuilder sb, int indent) {
        for (int i = 0; i < indent; i++) {
            sb.append("     ");
        }
    }
    
    /**
     * Helper to pad string to the right
     */
    private static String padRight(String text, int length) {
        if (text == null) text = "";
        if (text.length() > length) {
            return text.substring(0, length - 3) + "...";
        }
        return String.format("%-" + length + "s", text);
    }
    
    /**
     * Generate execution statistics as a diagram
     */
    public static String visualizeStats(Map<String, String> results, long executionTime) {
        StringBuilder sb = new StringBuilder();
        
        sb.append("\n");
        sb.append("╔════════════════════════════════════════════════════════════════╗\n");
        sb.append("║                      EXECUTION STATISTICS                      ║\n");
        sb.append("╠════════════════════════════════════════════════════════════════╣\n");
        
        // Time statistics
        sb.append("║  Total Time: ").append(padRight(formatTime(executionTime), 50))
          .append("║\n");
        sb.append("║  Steps Executed: ").append(padRight(String.valueOf(results.size()), 46))
          .append("║\n");
        
        sb.append("╠════════════════════════════════════════════════════════════════╣\n");
        sb.append("║                         STEP BREAKDOWN                         ║\n");
        sb.append("╠════════════════════════════════════════════════════════════════╣\n");
        
        // Step breakdown
        Map<String, Integer> agentCounts = new HashMap<>();
        for (String stepId : results.keySet()) {
            String agent = extractAgentFromStepId(stepId);
            agentCounts.put(agent, agentCounts.getOrDefault(agent, 0) + 1);
        }
        
        for (Map.Entry<String, Integer> entry : agentCounts.entrySet()) {
            String bar = generateBar(entry.getValue(), results.size());
            sb.append("║  ").append(padRight(entry.getKey(), 15))
              .append(bar).append(" ")
              .append(padRight(entry.getValue() + " steps", 10))
              .append("║\n");
        }
        
        sb.append("╚════════════════════════════════════════════════════════════════╝\n");
        
        return sb.toString();
    }
    
    /**
     * Generate a progress bar
     */
    private static String generateBar(int value, int total) {
        int barLength = 30;
        int filled = (int) ((double) value / total * barLength);
        
        StringBuilder bar = new StringBuilder("[");
        for (int i = 0; i < barLength; i++) {
            if (i < filled) {
                bar.append("█");
            } else {
                bar.append("░");
            }
        }
        bar.append("]");
        
        return bar.toString();
    }
    
    /**
     * Format time in human-readable format
     */
    private static String formatTime(long milliseconds) {
        if (milliseconds < 1000) {
            return milliseconds + " ms";
        } else if (milliseconds < 60000) {
            return String.format("%.1f seconds", milliseconds / 1000.0);
        } else {
            long minutes = milliseconds / 60000;
            long seconds = (milliseconds % 60000) / 1000;
            return String.format("%d min %d sec", minutes, seconds);
        }
    }
    
    /**
     * Extract agent name from step ID
     */
    private static String extractAgentFromStepId(String stepId) {
        if (stepId.contains("_")) {
            String[] parts = stepId.split("_");
            if (parts.length > 1) {
                return parts[0];
            }
        }
        return stepId;
    }
}