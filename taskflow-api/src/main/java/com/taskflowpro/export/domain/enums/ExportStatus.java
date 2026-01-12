package com.taskflowpro.export.domain.enums;

public enum ExportStatus {
    PENDING,
    PROCESSING,
    DONE,
    FAILED;

    public boolean isTerminal() {
        return this == DONE || this == FAILED;
    }

    public boolean isPending() {
        return this == PENDING;
    }
}
