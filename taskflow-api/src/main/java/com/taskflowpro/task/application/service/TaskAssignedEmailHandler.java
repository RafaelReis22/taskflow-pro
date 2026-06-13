package com.taskflowpro.task.application.service;

import com.taskflowpro.auth.application.port.out.EmailServicePort;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskAssignedEmailHandler {

    private final UserRepositoryPort userRepository;
    private final EmailServicePort emailService;

    @Value("${app.frontend-url:http://localhost:3000}")
    private String frontendUrl;

    @Async
    public void notifyAssignee(UUID taskId, String taskTitle, UUID assigneeId,
                               UUID projectId, String projectName) {
        userRepository.findById(assigneeId).ifPresentOrElse(user -> {
            String taskUrl = frontendUrl + "/dashboard/projects/" + projectId + "?task=" + taskId;
            emailService.sendTaskAssigned(user.getEmail(), user.getFirstName(),
                taskTitle, projectName, taskUrl);
            log.debug("Email de atribuição enviado: user={} task={}", assigneeId, taskId);
        }, () -> log.warn("Usuário assignee não encontrado para email: {}", assigneeId));
    }
}
