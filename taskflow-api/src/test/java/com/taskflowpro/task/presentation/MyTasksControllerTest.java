package com.taskflowpro.task.presentation;

import com.taskflowpro.shared.response.ApiResponse;
import com.taskflowpro.task.application.dto.response.TaskResponse;
import com.taskflowpro.task.application.service.TaskService;
import com.taskflowpro.task.domain.enums.TaskPriority;
import com.taskflowpro.task.domain.enums.TaskStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("MyTasksController")
class MyTasksControllerTest {

    @Mock
    private TaskService taskService;

    private MyTasksController controller;

    @BeforeEach
    void setUp() {
        controller = new MyTasksController(taskService);
    }

    @Nested
    @DisplayName("listMyTasks")
    class ListMyTasks {

        @Test
        @DisplayName("delega para o serviço com os filtros de status e tamanho informados")
        void deveDelegarParaOServico() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            List<TaskStatus> status = List.of(TaskStatus.TODO, TaskStatus.IN_PROGRESS);
            TaskResponse task = new TaskResponse(UUID.randomUUID(), UUID.randomUUID(), null,
                "Tarefa", null, TaskStatus.TODO, TaskPriority.MEDIUM, null, null,
                UUID.randomUUID(), null, null, null, 1, null, null);
            when(taskService.listMyTasks(orgId, userId, status, 5)).thenReturn(List.of(task));

            ResponseEntity<ApiResponse<List<TaskResponse>>> response =
                controller.listMyTasks(orgId, 5, status, userId.toString());

            assertThat(response.getBody().getData()).containsExactly(task);
        }
    }
}
