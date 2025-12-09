package com.taskflowpro.notification.presentation;

import com.taskflowpro.notification.application.dto.response.NotificationResponse;
import com.taskflowpro.notification.application.dto.response.UnreadCountResponse;
import com.taskflowpro.notification.application.service.NotificationService;
import com.taskflowpro.shared.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Tag(name = "Notificações", description = "Gerenciamento de notificações do usuário")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    @Operation(summary = "Listar todas as notificações do usuário autenticado")
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> list(
            @AuthenticationPrincipal String userId) {

        List<NotificationResponse> notifications =
            notificationService.listByUser(UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(notifications));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Contar notificações não lidas")
    public ResponseEntity<ApiResponse<UnreadCountResponse>> unreadCount(
            @AuthenticationPrincipal String userId) {

        return ResponseEntity.ok(ApiResponse.ok(
            notificationService.countUnread(UUID.fromString(userId))));
    }

    @PutMapping("/{id}/read")
    @Operation(summary = "Marcar notificação como lida")
    public ResponseEntity<ApiResponse<NotificationResponse>> markAsRead(
            @PathVariable UUID id,
            @AuthenticationPrincipal String userId) {

        NotificationResponse response =
            notificationService.markAsRead(id, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PutMapping("/read-all")
    @Operation(summary = "Marcar todas as notificações como lidas")
    public ResponseEntity<ApiResponse<Void>> markAllAsRead(
            @AuthenticationPrincipal String userId) {

        notificationService.markAllAsRead(UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Excluir notificação")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal String userId) {

        notificationService.delete(id, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(null));
    }
}
