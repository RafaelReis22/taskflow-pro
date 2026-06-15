package com.taskflowpro.notification.presentation;

import com.taskflowpro.notification.application.service.NotificationPublisher;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Tag(name = "Notificações", description = "Stream SSE de notificações em tempo real")
public class NotificationStreamController {

    private final NotificationPublisher notificationPublisher;

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Conectar ao stream SSE de notificações do usuário")
    public SseEmitter stream(@AuthenticationPrincipal String userId) {
        return notificationPublisher.subscribe(UUID.fromString(userId));
    }
}
