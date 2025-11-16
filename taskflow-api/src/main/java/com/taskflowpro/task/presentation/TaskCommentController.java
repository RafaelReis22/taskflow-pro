package com.taskflowpro.task.presentation;

import com.taskflowpro.shared.response.ApiResponse;
import com.taskflowpro.task.application.dto.request.CreateCommentRequest;
import com.taskflowpro.task.application.dto.response.TaskCommentResponse;
import com.taskflowpro.task.application.service.TaskCommentService;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/organizations/{orgId}/projects/{projectId}/tasks/{taskId}/comments")
@RequiredArgsConstructor
@Tag(name = "Comentários de Tarefas", description = "Gerenciamento de comentários em tarefas")
public class TaskCommentController {

    private final TaskCommentService commentService;

    @GetMapping
    @Operation(summary = "Listar comentários da tarefa")
    public ResponseEntity<ApiResponse<List<TaskCommentResponse>>> listComments(
            @PathVariable UUID orgId,
            @PathVariable UUID projectId,
            @PathVariable UUID taskId,
            @AuthenticationPrincipal String userId) {

        List<TaskCommentResponse> comments =
            commentService.listComments(orgId, projectId, taskId, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(comments));
    }

    @PostMapping
    @Operation(summary = "Adicionar comentário à tarefa")
    public ResponseEntity<ApiResponse<TaskCommentResponse>> addComment(
            @PathVariable UUID orgId,
            @PathVariable UUID projectId,
            @PathVariable UUID taskId,
            @Valid @RequestBody CreateCommentRequest request,
            @AuthenticationPrincipal String userId) {

        TaskCommentResponse comment =
            commentService.addComment(orgId, projectId, taskId, request, UUID.fromString(userId));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(comment));
    }

    @DeleteMapping("/{commentId}")
    @Operation(summary = "Excluir comentário")
    public ResponseEntity<ApiResponse<Void>> deleteComment(
            @PathVariable UUID orgId,
            @PathVariable UUID projectId,
            @PathVariable UUID taskId,
            @PathVariable UUID commentId,
            @AuthenticationPrincipal String userId) {

        commentService.deleteComment(orgId, projectId, taskId, commentId, UUID.fromString(userId));
        return ResponseEntity.ok(ApiResponse.ok(null));
    }
}
