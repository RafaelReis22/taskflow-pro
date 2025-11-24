package com.taskflowpro.task.domain.enums;

public enum TaskPriority {
    NONE,
    LOW,
    MEDIUM,
    HIGH,
    URGENT;

    public boolean isHighPriority() {
        return this == HIGH || this == URGENT;
    }
}
