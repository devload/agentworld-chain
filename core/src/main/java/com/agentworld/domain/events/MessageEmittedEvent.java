package com.agentworld.domain.events;

import com.agentworld.domain.DomainEvent;
import com.agentworld.domain.Message;

public class MessageEmittedEvent extends DomainEvent {
    private final Message message;

    public MessageEmittedEvent(Message message) {
        super("message.emitted", message.getCorrelationId());
        this.message = message;
        addTag("messageId", message.getId());
        addTag("fromId", message.getFromId());
        addTag("toId", message.getToId());
        addTag("channel", message.getChannel().toString());
        addTag("kind", message.getKind().toString());
    }

    public Message getMessage() {
        return message;
    }
}