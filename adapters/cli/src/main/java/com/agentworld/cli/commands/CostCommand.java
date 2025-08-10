package com.agentworld.cli.commands;

import org.springframework.stereotype.Component;
import picocli.CommandLine;

@Component
@CommandLine.Command(
    name = "cost",
    description = "Monitor costs and usage",
    mixinStandardHelpOptions = true
)
public class CostCommand implements Runnable {

    @Override
    public void run() {
        System.out.println("Cost monitoring commands (to be implemented):");
        System.out.println("  watch   - Monitor real-time costs");
        System.out.println("  report  - Generate cost report");
    }
}