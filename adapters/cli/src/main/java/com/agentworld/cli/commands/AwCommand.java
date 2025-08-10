package com.agentworld.cli.commands;

import com.agentworld.application.WorkflowEngine;
import com.agentworld.cli.services.AgentService;
import com.agentworld.cli.services.TaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import picocli.CommandLine;

@Component
@CommandLine.Command(
    name = "aw",
    description = "AgentWorld CLI - Agent communication and management system",
    mixinStandardHelpOptions = true,
    version = "AgentWorld 1.0.0",
    subcommands = {
        InitCommand.class,
        AgentCommand.class,
        TaskCommand.class,
        RunCommand.class,
        ChainCommand.class,
        LogCommand.class,
        CostCommand.class
    }
)
public class AwCommand implements Runnable {

    @Autowired
    private AgentService agentService;
    
    @Autowired
    private TaskService taskService;
    
    @Autowired(required = false)
    private WorkflowEngine workflowEngine;

    @Override
    public void run() {
        System.out.println("AgentWorld CLI v1.0.0");
        System.out.println("Use 'aw --help' for available commands");
    }
    
    public AgentService getAgentService() {
        return agentService;
    }
    
    public TaskService getTaskService() {
        return taskService;
    }
    
    public WorkflowEngine getWorkflowEngine() {
        return workflowEngine;
    }
}