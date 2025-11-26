package com.taskflowpro.task.presentation;

import com.taskflowpro.shared.response.ApiResponse;
import com.taskflowpro.task.application.dto.request.CreateTaskRequest;
import com.taskflowpro.task.application.dto.request.UpdateTaskRequest;
import com.taskflowpro.task.application.dto.response.TaskResponse;
import com.taskflowpro.task.application.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/organizations/{orgId}/projects/{projectId}/tasks")
@RequiredArgsConstructor
@Tag(name = "Tarefas", description = "Gerenciamento de tarefas do projeto")
public class TaskController {

    private final TaskService taskService;

    @GetMapping
    @Operation(summary = "Listar tarefas do projeto")
    public ResponseEntity<ApiResponse<List<TaskResponse>>> listTasks(
            @PathVariable UUID orgId,
            @PathVariable UUID projectId,
            @AuthenticationPrincipal String userId) {

        List<TaskResponse> tasks = taskService.listByProject(orgId, projectId, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(tasks));
    }

    @GetMapping("/{taskId}")
    @Operation(summary = "Buscar tarefa por ID")
    public ResponseEntity<ApiResponse<TaskResponse>> getTask(
            @PathVariable UUID orgId,
            @PathVariable UUID projectId,
            @PathVariable UUID taskId,
            @AuthenticationPrincipal String userId) {

        TaskResponse task = taskService.findById(orgId, projectId, taskId, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(task));
    }

    @PostMapping
    @Operation(summary = "Criar nova tarefa")
    public ResponseEntity<ApiResponse<TaskResponse>> createTask(
            @PathVariable UUID orgId,
            @PathVariable UUID projectId,
            @Valid @RequestBody CreateTaskRequest request,
            @AuthenticationPrincipal String userId) {

        TaskResponse task = taskService.create(orgId, projectId, request, UUID.fromString(userId));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(task));
    }

    @PutMapping("/{taskId}")
    @Operation(summary = "Atualizar tarefa")
    public ResponseEntity<ApiResponse<TaskResponse>> updateTask(
            @PathVariable UUID orgId,
            @PathVariable UUID projectId,
            @PathVariable UUID taskId,
            @Valid @RequestBody UpdateTaskRequest request,
            @AuthenticationPrincipal String userId) {

        TaskResponse task = taskService.update(orgId, projectId, taskId, request, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(task));
    }

    @DeleteMapping("/{taskId}")
    @Operation(summary = "Excluir tarefa (soft delete)")
    public ResponseEntity<ApiResponse<Void>> deleteTask(
            @PathVariable UUID orgId,
            @PathVariable UUID projectId,
            @PathVariable UUID taskId,
            @AuthenticationPrincipal String userId) {

        taskService.delete(orgId, projectId, taskId, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(null));
    }
}
