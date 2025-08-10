package com.agentworld.application;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Visualizes chain execution in real-time, showing the flow and messages
 */
public class ExecutionVisualizer {
    
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");
    private final List<ExecutionEvent> events = new CopyOnWriteArrayList<>();
    private final Map<String, StepExecution> stepExecutions = new ConcurrentHashMap<>();
    private final Map<String, Integer> stepIndentLevels = new ConcurrentHashMap<>();
    private long startTime;
    private String chainName;
    
    public static class ExecutionEvent {
        public enum EventType {
            CHAIN_START, CHAIN_END,
            STEP_START, STEP_END,
            REQUEST_SENT, RESPONSE_RECEIVED,
            LOOP_ITERATION, CONDITION_EVAL,
            PARALLEL_FORK, PARALLEL_JOIN,
            ERROR, WARNING
        }
        
        private final LocalDateTime timestamp;
        private final EventType type;
        private final String stepId;
        private final String message;
        private final Map<String, Object> metadata;
        
        public ExecutionEvent(EventType type, String stepId, String message) {
            this.timestamp = LocalDateTime.now();
            this.type = type;
            this.stepId = stepId;
            this.message = message;
            this.metadata = new HashMap<>();
        }
        
        public ExecutionEvent withMetadata(String key, Object value) {
            metadata.put(key, value);
            return this;
        }
        
        // Getters
        public LocalDateTime getTimestamp() { return timestamp; }
        public EventType getType() { return type; }
        public String getStepId() { return stepId; }
        public String getMessage() { return message; }
        public Map<String, Object> getMetadata() { return metadata; }
    }
    
    public static class StepExecution {
        private final String stepId;
        private final String stepType;
        private final String agent;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private String request;
        private String response;
        private String status; // "running", "completed", "failed", "skipped"
        private long duration;
        
        public StepExecution(String stepId, String stepType, String agent) {
            this.stepId = stepId;
            this.stepType = stepType;
            this.agent = agent;
            this.status = "pending";
        }
        
        // Getters and setters
        public String getStepId() { return stepId; }
        public String getStepType() { return stepType; }
        public String getAgent() { return agent; }
        public LocalDateTime getStartTime() { return startTime; }
        public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }
        public LocalDateTime getEndTime() { return endTime; }
        public void setEndTime(LocalDateTime endTime) { this.endTime = endTime; }
        public String getRequest() { return request; }
        public void setRequest(String request) { this.request = request; }
        public String getResponse() { return response; }
        public void setResponse(String response) { this.response = response; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public long getDuration() { return duration; }
        public void setDuration(long duration) { this.duration = duration; }
    }
    
    public ExecutionVisualizer(String chainName) {
        this.chainName = chainName;
        this.startTime = System.currentTimeMillis();
    }
    
    // Event recording methods
    public void recordChainStart(String chainName) {
        this.chainName = chainName;
        this.startTime = System.currentTimeMillis();
        events.add(new ExecutionEvent(ExecutionEvent.EventType.CHAIN_START, null, 
            "Starting chain: " + chainName));
    }
    
    public void recordChainEnd() {
        long duration = System.currentTimeMillis() - startTime;
        events.add(new ExecutionEvent(ExecutionEvent.EventType.CHAIN_END, null, 
            "Chain completed in " + duration + "ms"));
    }
    
    public void recordStepStart(String stepId, String stepType, String agent) {
        StepExecution exec = new StepExecution(stepId, stepType, agent);
        exec.setStartTime(LocalDateTime.now());
        exec.setStatus("running");
        stepExecutions.put(stepId, exec);
        
        events.add(new ExecutionEvent(ExecutionEvent.EventType.STEP_START, stepId, 
            String.format("Starting %s step: %s [%s]", stepType, stepId, agent)));
    }
    
    public void recordStepEnd(String stepId, boolean success) {
        StepExecution exec = stepExecutions.get(stepId);
        if (exec != null) {
            exec.setEndTime(LocalDateTime.now());
            exec.setStatus(success ? "completed" : "failed");
            if (exec.getStartTime() != null && exec.getEndTime() != null) {
                long duration = java.time.Duration.between(exec.getStartTime(), exec.getEndTime()).toMillis();
                exec.setDuration(duration);
            }
        }
        
        events.add(new ExecutionEvent(ExecutionEvent.EventType.STEP_END, stepId,
            String.format("Step %s %s", stepId, success ? "completed" : "failed")));
    }
    
    public void recordRequest(String stepId, String request) {
        StepExecution exec = stepExecutions.get(stepId);
        if (exec != null) {
            exec.setRequest(request);
        }
        
        events.add(new ExecutionEvent(ExecutionEvent.EventType.REQUEST_SENT, stepId, 
            "Request sent")
            .withMetadata("request", truncate(request, 200)));
    }
    
    public void recordResponse(String stepId, String response) {
        StepExecution exec = stepExecutions.get(stepId);
        if (exec != null) {
            exec.setResponse(response);
        }
        
        events.add(new ExecutionEvent(ExecutionEvent.EventType.RESPONSE_RECEIVED, stepId,
            "Response received")
            .withMetadata("response", truncate(response, 200)));
    }
    
    public void recordLoopIteration(String loopId, int iteration, int total) {
        events.add(new ExecutionEvent(ExecutionEvent.EventType.LOOP_ITERATION, loopId,
            String.format("Loop iteration %d/%d", iteration, total)));
    }
    
    public void recordConditionEvaluation(String conditionId, String condition, boolean result) {
        events.add(new ExecutionEvent(ExecutionEvent.EventType.CONDITION_EVAL, conditionId,
            String.format("Condition evaluated: %s", result ? "TRUE" : "FALSE"))
            .withMetadata("condition", condition)
            .withMetadata("result", result));
    }
    
    public void recordParallelFork(String parallelId, int branches) {
        events.add(new ExecutionEvent(ExecutionEvent.EventType.PARALLEL_FORK, parallelId,
            String.format("Forking %d parallel branches", branches)));
    }
    
    public void recordParallelJoin(String parallelId) {
        events.add(new ExecutionEvent(ExecutionEvent.EventType.PARALLEL_JOIN, parallelId,
            "Joining parallel branches"));
    }
    
    public void recordError(String stepId, String error) {
        events.add(new ExecutionEvent(ExecutionEvent.EventType.ERROR, stepId, error));
    }
    
    /**
     * Generate real-time execution flow diagram
     */
    public String generateFlowDiagram() {
        StringBuilder sb = new StringBuilder();
        
        // Header
        sb.append("\n");
        sb.append("╔════════════════════════════════════════════════════════════════╗\n");
        sb.append("║           EXECUTION FLOW: ").append(padRight(chainName, 36)).append("║\n");
        sb.append("╚════════════════════════════════════════════════════════════════╝\n");
        sb.append("\n");
        
        int currentIndent = 0;
        Map<String, Integer> indentLevels = new HashMap<>();
        
        for (ExecutionEvent event : events) {
            String timeStr = event.getTimestamp().format(TIME_FORMAT);
            
            switch (event.getType()) {
                case CHAIN_START:
                    sb.append(timeStr).append(" ┌─── START: ").append(event.getMessage()).append("\n");
                    sb.append("         │\n");
                    break;
                    
                case STEP_START:
                    String stepId = event.getStepId();
                    StepExecution exec = stepExecutions.get(stepId);
                    
                    appendIndent(sb, currentIndent);
                    sb.append(timeStr).append(" ├──▶ ");
                    
                    if (exec != null) {
                        sb.append(getStepIcon(exec.getStepType(), exec.getAgent()));
                        sb.append(" [").append(exec.getStatus().toUpperCase()).append("] ");
                    }
                    sb.append(event.getMessage()).append("\n");
                    
                    indentLevels.put(stepId, currentIndent);
                    break;
                    
                case REQUEST_SENT:
                    Integer indent = indentLevels.get(event.getStepId());
                    if (indent != null) {
                        appendIndent(sb, indent + 1);
                        sb.append(timeStr).append(" │   ➤ REQUEST: ");
                        Object req = event.getMetadata().get("request");
                        if (req != null) {
                            sb.append("\n");
                            appendIndent(sb, indent + 1);
                            sb.append("         │   ┌────────────────────────────────────┐\n");
                            String[] lines = wrapText(req.toString(), 35);
                            for (String line : lines) {
                                appendIndent(sb, indent + 1);
                                sb.append("         │   │ ").append(padRight(line, 35)).append("│\n");
                            }
                            appendIndent(sb, indent + 1);
                            sb.append("         │   └────────────────────────────────────┘\n");
                        } else {
                            sb.append("[empty]\n");
                        }
                    }
                    break;
                    
                case RESPONSE_RECEIVED:
                    indent = indentLevels.get(event.getStepId());
                    if (indent != null) {
                        appendIndent(sb, indent + 1);
                        sb.append(timeStr).append(" │   ◀ RESPONSE: ");
                        Object resp = event.getMetadata().get("response");
                        if (resp != null) {
                            sb.append("\n");
                            appendIndent(sb, indent + 1);
                            sb.append("         │   ┌────────────────────────────────────┐\n");
                            String[] lines = wrapText(resp.toString(), 35);
                            for (String line : lines) {
                                appendIndent(sb, indent + 1);
                                sb.append("         │   │ ").append(padRight(line, 35)).append("│\n");
                            }
                            appendIndent(sb, indent + 1);
                            sb.append("         │   └────────────────────────────────────┘\n");
                        } else {
                            sb.append("[empty]\n");
                        }
                    }
                    break;
                    
                case STEP_END:
                    indent = indentLevels.get(event.getStepId());
                    if (indent != null) {
                        appendIndent(sb, indent);
                        StepExecution stepExec = stepExecutions.get(event.getStepId());
                        if (stepExec != null && stepExec.getDuration() > 0) {
                            sb.append(timeStr).append(" ├──✓ ").append(event.getMessage())
                              .append(" (").append(stepExec.getDuration()).append("ms)\n");
                        } else {
                            sb.append(timeStr).append(" ├──✓ ").append(event.getMessage()).append("\n");
                        }
                        appendIndent(sb, currentIndent);
                        sb.append("         │\n");
                    }
                    break;
                    
                case LOOP_ITERATION:
                    appendIndent(sb, currentIndent);
                    sb.append(timeStr).append(" ├─🔄 ").append(event.getMessage()).append("\n");
                    currentIndent++;
                    break;
                    
                case CONDITION_EVAL:
                    appendIndent(sb, currentIndent);
                    Boolean result = (Boolean) event.getMetadata().get("result");
                    String icon = result != null && result ? "✓" : "✗";
                    sb.append(timeStr).append(" ├─❓ ").append(event.getMessage())
                      .append(" [").append(icon).append("]\n");
                    if (result != null && result) {
                        currentIndent++;
                    }
                    break;
                    
                case PARALLEL_FORK:
                    appendIndent(sb, currentIndent);
                    sb.append(timeStr).append(" ├─⚡ ").append(event.getMessage()).append("\n");
                    currentIndent++;
                    break;
                    
                case PARALLEL_JOIN:
                    currentIndent = Math.max(0, currentIndent - 1);
                    appendIndent(sb, currentIndent);
                    sb.append(timeStr).append(" ├─⚡ ").append(event.getMessage()).append("\n");
                    break;
                    
                case ERROR:
                    appendIndent(sb, currentIndent);
                    sb.append(timeStr).append(" ├─❌ ERROR: ").append(event.getMessage()).append("\n");
                    break;
                    
                case CHAIN_END:
                    sb.append(timeStr).append(" └─── END: ").append(event.getMessage()).append("\n");
                    break;
            }
        }
        
        return sb.toString();
    }
    
    /**
     * Generate execution summary with statistics
     */
    public String generateExecutionSummary() {
        StringBuilder sb = new StringBuilder();
        
        sb.append("\n");
        sb.append("╔════════════════════════════════════════════════════════════════╗\n");
        sb.append("║                     EXECUTION SUMMARY                          ║\n");
        sb.append("╠════════════════════════════════════════════════════════════════╣\n");
        
        // Overall statistics
        long totalDuration = System.currentTimeMillis() - startTime;
        int totalSteps = stepExecutions.size();
        long completedSteps = stepExecutions.values().stream()
            .filter(s -> "completed".equals(s.getStatus())).count();
        long failedSteps = stepExecutions.values().stream()
            .filter(s -> "failed".equals(s.getStatus())).count();
        
        sb.append("║  Total Duration: ").append(padRight(formatDuration(totalDuration), 46))
          .append("║\n");
        sb.append("║  Total Steps: ").append(padRight(String.valueOf(totalSteps), 49))
          .append("║\n");
        sb.append("║  Completed: ").append(padRight(String.valueOf(completedSteps), 51))
          .append("║\n");
        sb.append("║  Failed: ").append(padRight(String.valueOf(failedSteps), 54))
          .append("║\n");
        
        sb.append("╠════════════════════════════════════════════════════════════════╣\n");
        sb.append("║                        STEP DETAILS                            ║\n");
        sb.append("╠════════════════════════════════════════════════════════════════╣\n");
        
        // Step details
        for (StepExecution step : stepExecutions.values()) {
            String status = getStatusIcon(step.getStatus()) + " " + step.getStatus().toUpperCase();
            sb.append("║  ").append(padRight(step.getStepId(), 20))
              .append(" │ ").append(padRight(status, 15))
              .append(" │ ").append(padRight(formatDuration(step.getDuration()), 10))
              .append(" ║\n");
            
            // Show truncated request/response if available
            if (step.getRequest() != null && !step.getRequest().isEmpty()) {
                sb.append("║    → Request: ").append(
                    padRight(truncate(step.getRequest(), 47), 48)).append("║\n");
            }
            if (step.getResponse() != null && !step.getResponse().isEmpty()) {
                sb.append("║    ← Response: ").append(
                    padRight(truncate(step.getResponse(), 46), 47)).append("║\n");
            }
            sb.append("║").append(" ".repeat(64)).append("║\n");
        }
        
        sb.append("╚════════════════════════════════════════════════════════════════╝\n");
        
        return sb.toString();
    }
    
    // Helper methods
    private String getStepIcon(String stepType, String agent) {
        if ("loop".equals(stepType)) return "🔄";
        if ("condition".equals(stepType)) return "❓";
        if ("parallel".equals(stepType)) return "⚡";
        
        // Agent-based icons
        if (agent != null) {
            switch (agent.toLowerCase()) {
                case "architect": return "🏗️";
                case "developer": return "💻";
                case "analyzer": return "🔍";
                case "tester": return "🧪";
                case "reviewer": return "👁️";
                case "documenter": return "📝";
                default: return "👤";
            }
        }
        return "▶";
    }
    
    private String getStatusIcon(String status) {
        switch (status) {
            case "completed": return "✅";
            case "failed": return "❌";
            case "running": return "🔄";
            case "skipped": return "⏭️";
            default: return "⏸️";
        }
    }
    
    private void appendIndent(StringBuilder sb, int level) {
        for (int i = 0; i < level; i++) {
            sb.append("         ");
        }
    }
    
    private String padRight(String text, int length) {
        if (text == null) text = "";
        if (text.length() > length) {
            return text.substring(0, length - 3) + "...";
        }
        return String.format("%-" + length + "s", text);
    }
    
    private String truncate(String text, int maxLength) {
        if (text == null) return "";
        if (text.length() <= maxLength) return text;
        return text.substring(0, maxLength - 3) + "...";
    }
    
    private String[] wrapText(String text, int lineLength) {
        if (text == null || text.isEmpty()) return new String[0];
        
        List<String> lines = new ArrayList<>();
        String[] words = text.split("\\s+");
        StringBuilder currentLine = new StringBuilder();
        
        for (String word : words) {
            if (currentLine.length() + word.length() + 1 > lineLength) {
                if (currentLine.length() > 0) {
                    lines.add(currentLine.toString());
                    currentLine = new StringBuilder();
                }
            }
            if (currentLine.length() > 0) currentLine.append(" ");
            currentLine.append(word);
        }
        
        if (currentLine.length() > 0) {
            lines.add(currentLine.toString());
        }
        
        return lines.toArray(new String[0]);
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