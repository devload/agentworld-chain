package com.agentworld.cli.commands;

import com.agentworld.cli.services.TaskService;
import com.agentworld.domain.Task;
import com.agentworld.domain.TaskPriority;
import com.agentworld.domain.TaskType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import picocli.CommandLine;

import java.io.File;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

@Component
@CommandLine.Command(
    name = "task",
    description = "Manage tasks",
    mixinStandardHelpOptions = true,
    subcommands = {
        TaskCommand.NewTask.class,
        TaskCommand.ListTasks.class,
        TaskCommand.ShowTask.class,
        TaskCommand.CancelTask.class
    }
)
public class TaskCommand implements Runnable {

    @Override
    public void run() {
        System.out.println("Task management commands:");
        System.out.println("  new     - Create a new task");
        System.out.println("  ls      - List tasks");
        System.out.println("  show    - Show task details");
        System.out.println("  cancel  - Cancel a task");
    }

    @Component
    @CommandLine.Command(
        name = "new",
        description = "Create a new task"
    )
    static class NewTask implements Runnable {

        @Autowired
        private TaskService taskService;

        @CommandLine.Option(
            names = {"-f", "--file"},
            description = "Task input from file"
        )
        private File inputFile;

        @CommandLine.Option(
            names = {"-i", "--input"},
            description = "Task input text"
        )
        private String input;

        @CommandLine.Option(
            names = {"-t", "--type"},
            description = "Task type: research, write, translate, review, analyze, code, test, deploy, monitor, custom",
            required = true
        )
        private TaskType type;

        @CommandLine.Option(
            names = {"--goal"},
            description = "Task goal description",
            required = true
        )
        private String goal;

        @CommandLine.Option(
            names = {"--team"},
            description = "Owner team ID",
            defaultValue = "default"
        )
        private String team;

        @CommandLine.Option(
            names = {"--priority"},
            description = "Priority: low, normal, high, urgent, critical",
            defaultValue = "normal"
        )
        private TaskPriority priority;

        @CommandLine.Option(
            names = {"--deadline"},
            description = "Deadline in ISO format (2024-12-31T23:59:59)"
        )
        private String deadline;

        @CommandLine.Option(
            names = {"--constraints"},
            description = "Task constraints (comma-separated)",
            split = ","
        )
        private List<String> constraints;

        @Override
        public void run() {
            try {
                String taskInput = getTaskInput();
                LocalDateTime deadlineDateTime = parseDeadline();
                List<String> taskConstraints = constraints != null ? constraints : Arrays.asList();

                Task task = taskService.createTask(type, taskInput, goal, taskConstraints, 
                                                 priority, deadlineDateTime, team);
                
                System.out.printf("✓ Task created successfully: %s%n", task.getId());
                System.out.printf("  Type: %s%n", task.getType());
                System.out.printf("  Goal: %s%n", task.getGoal());
                System.out.printf("  Priority: %s%n", task.getPriority());
                System.out.printf("  Owner: %s%n", task.getOwnerId());
                if (task.getDeadline() != null) {
                    System.out.printf("  Deadline: %s%n", 
                                    task.getDeadline().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
                }
                
            } catch (Exception e) {
                System.err.printf("Error creating task: %s%n", e.getMessage());
                System.exit(1);
            }
        }

        private String getTaskInput() throws Exception {
            if (inputFile != null) {
                return Files.readString(inputFile.toPath());
            } else if (input != null) {
                return input;
            } else {
                throw new IllegalArgumentException("Either --file or --input must be provided");
            }
        }

        private LocalDateTime parseDeadline() {
            if (deadline == null) {
                return LocalDateTime.now().plusHours(24); // 기본 24시간 후
            }
            return LocalDateTime.parse(deadline, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        }
    }

    @Component
    @CommandLine.Command(
        name = "ls",
        description = "List tasks"
    )
    static class ListTasks implements Runnable {

        @Autowired
        private TaskService taskService;

        @CommandLine.Option(
            names = {"--status"},
            description = "Filter by status: pending, assigned, running, paused, completed, failed, cancelled"
        )
        private String status;

        @CommandLine.Option(
            names = {"--team"},
            description = "Filter by owner team"
        )
        private String team;

        @CommandLine.Option(
            names = {"--format"},
            description = "Output format: table, json",
            defaultValue = "table"
        )
        private String format;

        @Override
        public void run() {
            List<Task> tasks = taskService.listTasks(status, team);
            
            if (tasks.isEmpty()) {
                System.out.println("No tasks found");
                return;
            }

            if ("json".equals(format)) {
                printJsonFormat(tasks);
            } else {
                printTableFormat(tasks);
            }
        }

        private void printTableFormat(List<Task> tasks) {
            System.out.printf("%-12s %-12s %-10s %-12s %-15s %-20s%n", 
                            "ID", "TYPE", "STATUS", "PRIORITY", "OWNER", "GOAL");
            System.out.println("─".repeat(100));
            
            for (Task task : tasks) {
                String shortGoal = task.getGoal().length() > 18 ? 
                    task.getGoal().substring(0, 15) + "..." : task.getGoal();
                    
                System.out.printf("%-12s %-12s %-10s %-12s %-15s %-20s%n",
                                task.getId().substring(0, Math.min(12, task.getId().length())),
                                task.getType(),
                                task.getStatus(),
                                task.getPriority(),
                                task.getOwnerId(),
                                shortGoal);
            }
            
            System.out.printf("%nTotal: %d tasks%n", tasks.size());
        }

        private void printJsonFormat(List<Task> tasks) {
            System.out.println("[");
            for (int i = 0; i < tasks.size(); i++) {
                Task task = tasks.get(i);
                System.out.printf("  {\"id\": \"%s\", \"type\": \"%s\", \"status\": \"%s\", \"priority\": \"%s\"}",
                                task.getId(), task.getType(), task.getStatus(), task.getPriority());
                if (i < tasks.size() - 1) {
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
        name = "show",
        description = "Show detailed task information"
    )
    static class ShowTask implements Runnable {

        @Autowired
        private TaskService taskService;

        @CommandLine.Parameters(index = "0", description = "Task ID")
        private String taskId;

        @Override
        public void run() {
            Task task = taskService.getTask(taskId);
            if (task == null) {
                System.out.printf("Task '%s' not found%n", taskId);
                System.exit(1);
                return;
            }

            System.out.printf("Task: %s%n", task.getId());
            System.out.printf("  Type: %s%n", task.getType());
            System.out.printf("  Status: %s%n", task.getStatus());
            System.out.printf("  Priority: %s%n", task.getPriority());
            System.out.printf("  Owner: %s%n", task.getOwnerId());
            System.out.printf("  Goal: %s%n", task.getGoal());
            System.out.printf("  Created: %s%n", task.getCreatedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            System.out.printf("  Updated: %s%n", task.getUpdatedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            
            if (task.getDeadline() != null) {
                System.out.printf("  Deadline: %s%n", task.getDeadline().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            }
            
            if (task.getAssignedAgentId() != null) {
                System.out.printf("  Assigned to: %s%n", task.getAssignedAgentId());
            }
            
            if (!task.getConstraints().isEmpty()) {
                System.out.println("  Constraints:");
                task.getConstraints().forEach(constraint -> 
                    System.out.printf("    - %s%n", constraint));
            }
            
            if (task.getResult() != null) {
                System.out.printf("  Result: %s%n", task.getResult());
            }
            
            if (task.getErrorMessage() != null) {
                System.out.printf("  Error: %s%n", task.getErrorMessage());
            }
            
            System.out.printf("  Input: %s%n", task.getInput());
        }
    }

    @Component
    @CommandLine.Command(
        name = "cancel",
        description = "Cancel a task"
    )
    static class CancelTask implements Runnable {

        @Autowired
        private TaskService taskService;

        @CommandLine.Parameters(index = "0", description = "Task ID")
        private String taskId;

        @CommandLine.Option(
            names = {"--force"},
            description = "Force cancellation without confirmation"
        )
        private boolean force;

        @Override
        public void run() {
            try {
                if (!force) {
                    System.out.printf("Cancel task '%s'? (y/N): ", taskId);
                    String response = System.console() != null ? 
                        System.console().readLine() : "n";
                    if (!"y".equalsIgnoreCase(response.trim())) {
                        System.out.println("Cancelled");
                        return;
                    }
                }
                
                boolean cancelled = taskService.cancelTask(taskId);
                if (cancelled) {
                    System.out.printf("✓ Task '%s' cancelled successfully%n", taskId);
                } else {
                    System.out.printf("Task '%s' not found or cannot be cancelled%n", taskId);
                    System.exit(1);
                }
            } catch (Exception e) {
                System.err.printf("Error cancelling task: %s%n", e.getMessage());
                System.exit(1);
            }
        }
    }
}