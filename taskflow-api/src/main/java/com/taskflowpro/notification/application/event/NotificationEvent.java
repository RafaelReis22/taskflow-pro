package com.taskflowpro.notification.application.event;

import com.taskflowpro.notification.application.dto.request.CreateNotificationRequest;
import org.springframework.context.ApplicationEvent;

public class NotificationEvent extends ApplicationEvent {

    private final CreateNotificationRequest request;

    public NotificationEvent(Object source, CreateNotificationRequest request) {
        super(source);
        this.request = request;
    }

    public CreateNotificationRequest getRequest() {
        return request;
    }
}
