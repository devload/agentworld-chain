package com.agentworld.domain;

public enum MessageKind {
    TEXT,
    TOOL_CALL,
    TOOL_RESULT,
    EVENT,
    SYSTEM_NOTIFICATION,
    ERROR
}