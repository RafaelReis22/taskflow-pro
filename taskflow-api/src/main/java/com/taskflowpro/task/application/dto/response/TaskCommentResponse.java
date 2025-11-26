package com.taskflowpro.task.application.dto.response;

import com.taskflowpro.task.domain.entity.TaskComment;

import java.time.Instant;
import java.util.UUID;

public record TaskCommentResponse(
    UUID id,
    UUID taskId,
    UUID authorId,
    String authorName,
    String content,
    Instant createdAt,
    Instant updatedAt
) {
    public static TaskCommentResponse from(TaskComment comment) {
        String authorName = comment.getAuthor() != null
            ? comment.getAuthor().getFirstName() + " " + comment.getAuthor().getLastName()
            : null;
        UUID authorId = comment.getAuthor() != null ? comment.getAuthor().getId() : null;

        return new TaskCommentResponse(
            comment.getId(),
            comment.getTask().getId(),
            authorId,
            authorName,
            comment.getContent(),
            comment.getCreatedAt(),
            comment.getUpdatedAt()
        );
    }
}
