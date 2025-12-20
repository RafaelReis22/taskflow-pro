package com.taskflowpro.webhook.domain.enums;

public enum WebhookStatus {
    ACTIVE,
    DISABLED,
    FAILED;

    public boolean isActive() {
        return this == ACTIVE;
    }
}
