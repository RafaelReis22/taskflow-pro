package com.taskflowpro.webhook.domain.enums;

public enum WebhookDeliveryStatus {
    PENDING,
    SUCCESS,
    FAILED,
    RETRYING;

    public boolean isTerminal() {
        return this == SUCCESS || this == FAILED;
    }
}
