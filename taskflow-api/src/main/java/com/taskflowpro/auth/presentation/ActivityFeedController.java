package com.taskflowpro.auth.presentation;

import com.taskflowpro.auth.domain.entity.AuditLog;
import com.taskflowpro.auth.infrastructure.persistence.AuditLogJpaRepository;
import com.taskflowpro.shared.response.ApiResponse;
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
import java.util.Map;
import java.util.UUID;

@Tag(name = "Activity Feed", description = "Histórico de atividades por projeto")
@RestController
@RequestMapping("/api/v1/projects/{projectId}/activity")
@RequiredArgsConstructor
public class ActivityFeedController {

    private static final int DEFAULT_PAGE_SIZE = 20;

    private final AuditLogJpaRepository auditLogRepository;

    @Operation(summary = "Listar atividades de um projeto")
    @GetMapping
    public ResponseEntity<ApiResponse<Page<Map<String, Object>>>> getActivity(
            @PathVariable UUID projectId,
            @RequestParam(defaultValue = "0") int page) {

        Page<Map<String, Object>> feed = auditLogRepository
            .findByResourceIdOrderByCreatedAtDesc(projectId, PageRequest.of(page, DEFAULT_PAGE_SIZE))
            .map(this::toResponse);

        return ResponseEntity.ok(ApiResponse.ok(feed));
    }

    private Map<String, Object> toResponse(AuditLog log) {
        return Map.of(
            "id", log.getId(),
            "action", log.getAction().name(),
            "outcome", log.getOutcome(),
            "userId", log.getUserId() != null ? log.getUserId() : "",
            "createdAt", log.getCreatedAt() != null ? log.getCreatedAt() : Instant.now(),
            "details", log.getDetails()
        );
    }
}
