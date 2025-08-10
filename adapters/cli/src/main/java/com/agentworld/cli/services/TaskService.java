package com.agentworld.cli.services;

import com.agentworld.domain.*;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class TaskService {
    
    private final Map<String, Task> tasks = new ConcurrentHashMap<>();

    public Task createTask(TaskType type, String input, String goal, 
                         List<String> constraints, TaskPriority priority, 
                         LocalDateTime deadline, String ownerId) {
        Task task = new Task(type, input, goal, constraints, priority, deadline, ownerId);
        tasks.put(task.getId(), task);
        return task;
    }

    public List<Task> listTasks(String statusFilter, String teamFilter) {
        return tasks.values().stream()
            .filter(task -> statusFilter == null || 
                          task.getStatus().toString().equalsIgnoreCase(statusFilter))
            .filter(task -> teamFilter == null || 
                          task.getOwnerId().equals(teamFilter))
            .collect(Collectors.toList());
    }

    public Task getTask(String taskId) {
        return tasks.get(taskId);
    }

    public boolean cancelTask(String taskId) {
        Task task = tasks.get(taskId);
        if (task != null && task.getStatus() != TaskStatus.COMPLETED 
            && task.getStatus() != TaskStatus.CANCELLED) {
            task.cancel();
            return true;
        }
        return false;
    }

    // 테스트용 데이터 추가 메서드
    public void addSampleTasks() {
        Task task1 = new Task(
            TaskType.RESEARCH,
            "Research latest AI trends in 2024",
            "Comprehensive analysis of current AI developments",
            List.of("max_cost: $5", "timeout: 30min"),
            TaskPriority.HIGH,
            LocalDateTime.now().plusHours(2),
            "team-research"
        );
        tasks.put(task1.getId(), task1);

        Task task2 = new Task(
            TaskType.WRITE,
            "Create blog post about AI trends",
            "Write engaging blog post based on research",
            List.of("max_cost: $8", "word_count: 1500-2000"),
            TaskPriority.NORMAL,
            LocalDateTime.now().plusDays(1),
            "team-content"
        );
        tasks.put(task2.getId(), task2);
    }
}