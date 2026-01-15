package com.taskflowpro.webhook.application.event;

import org.springframework.context.ApplicationEvent;

import java.util.UUID;

public class WebhookDispatchEvent extends ApplicationEvent {

    private final UUID organizationId;
    private final String eventType;
    private final Object payload;

    public WebhookDispatchEvent(Object source, UUID organizationId, String eventType, Object payload) {
        super(source);
        this.organizationId = organizationId;
        this.eventType = eventType;
        this.payload = payload;
    }

    public UUID getOrganizationId() {
        return organizationId;
    }

    public String getEventType() {
        return eventType;
    }

    public Object getPayload() {
        return payload;
    }
}
