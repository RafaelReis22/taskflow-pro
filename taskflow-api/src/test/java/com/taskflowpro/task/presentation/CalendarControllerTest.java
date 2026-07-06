package com.taskflowpro.task.presentation;

import com.taskflowpro.shared.response.ApiResponse;
import com.taskflowpro.task.application.dto.response.CalendarTaskResponse;
import com.taskflowpro.task.application.service.CalendarService;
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

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("CalendarController")
class CalendarControllerTest {

    @Mock
    private CalendarService calendarService;

    private CalendarController controller;

    @BeforeEach
    void setUp() {
        controller = new CalendarController(calendarService);
    }

    @Nested
    @DisplayName("listTasksInRange")
    class ListTasksInRange {

        @Test
        @DisplayName("delega para o serviço com orgId, usuário e intervalo de datas informados")
        void deveDelegarParaOServico() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            LocalDate start = LocalDate.of(2026, 7, 1);
            LocalDate end = LocalDate.of(2026, 7, 31);
            CalendarTaskResponse task = new CalendarTaskResponse(
                UUID.randomUUID(), "Tarefa", TaskStatus.TODO, TaskPriority.MEDIUM,
                start.plusDays(5), UUID.randomUUID(), "Projeto", null, null);
            when(calendarService.listTasksInRange(orgId, userId, start, end))
                .thenReturn(List.of(task));

            ResponseEntity<ApiResponse<List<CalendarTaskResponse>>> response =
                controller.listTasksInRange(orgId, start, end, userId.toString());

            assertThat(response.getBody().getData()).containsExactly(task);
        }
    }
}
