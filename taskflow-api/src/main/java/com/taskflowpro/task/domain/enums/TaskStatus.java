package com.taskflowpro.task.domain.enums;

public enum TaskStatus {
    TODO,
    IN_PROGRESS,
    IN_REVIEW,
    DONE,
    CANCELLED;

    public boolean isTerminal() {
        return this == DONE || this == CANCELLED;
    }

    public boolean isActive() {
        return this == IN_PROGRESS || this == IN_REVIEW;
    }
}
