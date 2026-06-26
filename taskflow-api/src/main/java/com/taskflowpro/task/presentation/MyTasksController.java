package com.taskflowpro.task.presentation;

import com.taskflowpro.shared.response.ApiResponse;
import com.taskflowpro.task.application.dto.response.TaskResponse;
import com.taskflowpro.task.application.service.TaskService;
import com.taskflowpro.task.domain.enums.TaskStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/organizations/{orgId}/tasks")
@RequiredArgsConstructor
@Tag(name = "Tarefas", description = "Tarefas do usuário através da organização")
public class MyTasksController {

    private final TaskService taskService;

    @GetMapping("/my")
    @Operation(summary = "Listar tarefas atribuídas ao usuário autenticado em toda a organização")
    public ResponseEntity<ApiResponse<List<TaskResponse>>> listMyTasks(
            @PathVariable UUID orgId,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "TODO,IN_PROGRESS,IN_REVIEW,DONE") List<TaskStatus> status,
            @AuthenticationPrincipal String userId) {

        List<TaskResponse> tasks =
            taskService.listMyTasks(orgId, UUID.fromString(userId), status, size);
        return ResponseEntity.ok(ApiResponse.ok(tasks));
    }
}
