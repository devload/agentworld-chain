package com.agentworld.application;

import com.agentworld.domain.DomainEvent;

@FunctionalInterface
public interface EventHandler {
    void handle(DomainEvent event);
}