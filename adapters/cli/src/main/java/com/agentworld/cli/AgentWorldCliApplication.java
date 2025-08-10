package com.agentworld.cli;

import com.agentworld.cli.commands.AwCommand;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.ExitCodeGenerator;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import picocli.CommandLine;
import picocli.CommandLine.IFactory;

@SpringBootApplication
public class AgentWorldCliApplication implements CommandLineRunner, ExitCodeGenerator {

    private final IFactory factory;
    private final AwCommand awCommand;
    private int exitCode;

    public AgentWorldCliApplication(IFactory factory, AwCommand awCommand) {
        this.factory = factory;
        this.awCommand = awCommand;
    }

    @Override
    public void run(String... args) throws Exception {
        exitCode = new CommandLine(awCommand, factory).execute(args);
    }

    @Override
    public int getExitCode() {
        return exitCode;
    }

    public static void main(String[] args) {
        System.exit(SpringApplication.exit(SpringApplication.run(AgentWorldCliApplication.class, args)));
    }
}