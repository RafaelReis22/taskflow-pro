package com.taskflowpro.task.application.service;

import com.taskflowpro.auth.application.port.out.EmailServicePort;
import com.taskflowpro.task.domain.entity.Task;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class TaskDueDateScheduler {

    private final DueDateTaskRepository dueDateTaskRepository;
    private final EmailServicePort emailService;

    @Value("${app.frontend-url:http://localhost:3000}")
    private String frontendUrl;

    @Scheduled(cron = "0 0 8 * * *")
    public void enviarLembretesPrazo() {
        LocalDate amanha = LocalDate.now().plusDays(1);
        List<Task> tarefas = dueDateTaskRepository.findByDueDateAndDeletedAtIsNull(amanha);

        int enviados = 0;
        for (Task task : tarefas) {
            if (task.getAssignee() != null) {
                String taskUrl = frontendUrl + "/dashboard/projects/" + task.getProjectId()
                    + "?task=" + task.getId();
                emailService.sendDueDateReminder(
                    task.getAssignee().getEmail(),
                    task.getAssignee().getFirstName(),
                    task.getTitle(),
                    amanha,
                    taskUrl
                );
                enviados++;
            }
        }

        log.info("Lembretes de prazo enviados: {}/{} tarefas", enviados, tarefas.size());
    }
}
