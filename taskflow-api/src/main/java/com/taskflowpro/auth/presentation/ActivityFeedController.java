package com.taskflowpro.auth.presentation;

import com.taskflowpro.auth.application.service.ActivityFeedService;
import com.taskflowpro.auth.domain.entity.AuditLog;
import com.taskflowpro.shared.response.ApiResponse;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Tag(name = "Activity Feed", description = "Histórico de atividades por projeto")
@RestController
@RequestMapping("/api/v1/projects/{projectId}/activity")
@RequiredArgsConstructor
public class ActivityFeedController {

    private static final int DEFAULT_PAGE_SIZE = 20;

    private final ActivityFeedService activityFeedService;
    private final UserRepositoryPort userRepository;

    public record ActivityEntryResponse(
        UUID id,
        String action,
        String actorName,
        String resourceType,
        String details,
        Instant createdAt
    ) {}

    @Operation(summary = "Listar atividades de um projeto")
    @GetMapping
    public ResponseEntity<ApiResponse<Page<ActivityEntryResponse>>> getActivity(
            @PathVariable UUID projectId,
            @RequestParam(defaultValue = "0") int page) {

        Page<AuditLog> logs = activityFeedService
            .findByResourceId(projectId, PageRequest.of(page, DEFAULT_PAGE_SIZE));

        // Resolve os nomes dos autores em lote (uma consulta por usuário
        // distinto na página, não uma por entrada) — a página é pequena
        // (20 itens), então isso não vira um N+1 relevante na prática.
        Map<UUID, String> actorNames = new HashMap<>();
        Page<ActivityEntryResponse> response = logs.map(log -> toResponse(log, actorNames));

        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    private ActivityEntryResponse toResponse(AuditLog log, Map<UUID, String> actorNames) {
        String actorName = "Sistema";
        if (log.getUserId() != null) {
            actorName = actorNames.computeIfAbsent(log.getUserId(), this::resolveActorName);
        }
        return new ActivityEntryResponse(
            log.getId(),
            log.getAction().name(),
            actorName,
            log.getResourceType(),
            describe(log),
            log.getCreatedAt()
        );
    }

    private String resolveActorName(UUID userId) {
        return userRepository.findById(userId)
            .map(this::fullName)
            .orElse("Usuário removido");
    }

    private String fullName(User user) {
        return (user.getFirstName() + " " + user.getLastName()).strip();
    }

    private String describe(AuditLog log) {
        Map<String, Object> d = log.getDetails();
        return switch (log.getAction()) {
            case TASK_CREATED -> "criou a tarefa \"" + d.getOrDefault("title", "") + "\"";
            case TASK_STATUS_CHANGED -> "moveu \"" + d.getOrDefault("title", "") + "\" de "
                + d.getOrDefault("from", "") + " para " + d.getOrDefault("to", "");
            case TASK_DELETED -> "excluiu a tarefa \"" + d.getOrDefault("title", "") + "\"";
            case PROJECT_CREATED -> "criou o projeto \"" + d.getOrDefault("name", "") + "\"";
            case COMMENT_ADDED -> "comentou em \"" + d.getOrDefault("taskTitle", "") + "\"";
            case MEMBER_ADDED -> "adicionou um novo membro";
            default -> log.getAction().name().toLowerCase().replace('_', ' ');
        };
    }
}
