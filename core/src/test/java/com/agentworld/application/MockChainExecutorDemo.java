package com.agentworld.application;

import java.util.HashMap;
import java.util.Map;

/**
 * Mock chain executor for demonstrating visualization
 */
public class MockChainExecutorDemo {
    
    public static void main(String[] args) throws Exception {
        // Create visualizer
        ExecutionVisualizer visualizer = new ExecutionVisualizer("Demo Visualization Chain");
        
        // Start chain
        visualizer.recordChainStart("Demo Visualization Chain");
        Thread.sleep(100);
        
        // Step 1: Initial design
        visualizer.recordStepStart("initial_design", "agent", "architect");
        visualizer.recordRequest("initial_design", 
            "Design a simple REST API for a todo list. List just 3 endpoints briefly.");
        Thread.sleep(200);
        visualizer.recordResponse("initial_design", 
            "1. GET /todos - List all todos\n" +
            "2. POST /todos - Create new todo\n" +
            "3. DELETE /todos/{id} - Delete todo");
        visualizer.recordStepEnd("initial_design", true);
        Thread.sleep(100);
        
        // Step 2: Loop implementation
        visualizer.recordStepStart("implementation_loop", "loop", null);
        
        // Loop iteration 1
        visualizer.recordLoopIteration("implementation_loop", 1, 2);
        visualizer.recordStepStart("implement_endpoint_1", "agent", "developer");
        visualizer.recordRequest("implement_endpoint_1", 
            "Iteration 1: Implement one endpoint from the design.");
        Thread.sleep(200);
        visualizer.recordResponse("implement_endpoint_1", 
            "@GetMapping(\"/todos\")\npublic List<Todo> getAllTodos() {\n  return todoService.findAll();\n}");
        visualizer.recordStepEnd("implement_endpoint_1", true);
        
        // Loop iteration 2
        visualizer.recordLoopIteration("implementation_loop", 2, 2);
        visualizer.recordStepStart("implement_endpoint_2", "agent", "developer");
        visualizer.recordRequest("implement_endpoint_2", 
            "Iteration 2: Implement one endpoint from the design.");
        Thread.sleep(200);
        visualizer.recordResponse("implement_endpoint_2", 
            "@PostMapping(\"/todos\")\npublic Todo createTodo(@RequestBody Todo todo) {\n  return todoService.save(todo);\n}");
        visualizer.recordStepEnd("implement_endpoint_2", true);
        
        visualizer.recordStepEnd("implementation_loop", true);
        Thread.sleep(100);
        
        // Step 3: Parallel review
        visualizer.recordStepStart("parallel_review", "parallel", null);
        visualizer.recordParallelFork("parallel_review", 2);
        
        // Parallel branch 1: Code quality
        visualizer.recordStepStart("code_quality_check", "agent", "reviewer");
        visualizer.recordRequest("code_quality_check", 
            "Review code quality. Provide 2 brief points.");
        Thread.sleep(200);
        visualizer.recordResponse("code_quality_check", 
            "1. Good REST conventions followed\n" +
            "2. Minor issue: Missing input validation");
        visualizer.recordStepEnd("code_quality_check", true);
        
        // Parallel branch 2: Security
        visualizer.recordStepStart("security_check", "agent", "analyzer");
        visualizer.recordRequest("security_check", 
            "Check for security issues. List 2 brief points.");
        Thread.sleep(200);
        visualizer.recordResponse("security_check", 
            "1. Add authentication middleware\n" +
            "2. Implement rate limiting");
        visualizer.recordStepEnd("security_check", true);
        
        visualizer.recordParallelJoin("parallel_review");
        visualizer.recordStepEnd("parallel_review", true);
        Thread.sleep(100);
        
        // Step 4: Conditional improvement
        visualizer.recordStepStart("needs_improvement", "condition", null);
        visualizer.recordConditionEvaluation("needs_improvement", 
            "code_quality_check contains 'issue'", true);
        
        // Then branch: Refactor
        visualizer.recordStepStart("refactor", "agent", "developer");
        visualizer.recordRequest("refactor", 
            "Refactor the code to address issues. Be brief.");
        Thread.sleep(200);
        visualizer.recordResponse("refactor", 
            "Added @Valid annotation for input validation:\n" +
            "@PostMapping(\"/todos\")\npublic Todo createTodo(@Valid @RequestBody Todo todo)");
        visualizer.recordStepEnd("refactor", true);
        
        visualizer.recordStepEnd("needs_improvement", true);
        Thread.sleep(100);
        
        // Step 5: Final summary
        visualizer.recordStepStart("final_summary", "agent", "architect");
        visualizer.recordRequest("final_summary", 
            "Provide a final 2-line summary of the API implementation.");
        Thread.sleep(200);
        visualizer.recordResponse("final_summary", 
            "REST API implemented with basic CRUD operations for todos.\n" +
            "Includes validation and follows RESTful conventions.");
        visualizer.recordStepEnd("final_summary", true);
        
        // End chain
        visualizer.recordChainEnd();
        
        // Print visualizations
        System.out.println("\n" + "=".repeat(70));
        System.out.println("                    EXECUTION FLOW DIAGRAM");
        System.out.println("=".repeat(70));
        System.out.println(visualizer.generateFlowDiagram());
        
        System.out.println("\n" + "=".repeat(70));
        System.out.println("                    EXECUTION SUMMARY");
        System.out.println("=".repeat(70));
        System.out.println(visualizer.generateExecutionSummary());
    }
}