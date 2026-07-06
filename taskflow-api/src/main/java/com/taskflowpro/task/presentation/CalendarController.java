package com.taskflowpro.task.presentation;

import com.taskflowpro.shared.response.ApiResponse;
import com.taskflowpro.task.application.dto.response.CalendarTaskResponse;
import com.taskflowpro.task.application.service.CalendarService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/organizations/{orgId}/calendar")
@RequiredArgsConstructor
@Tag(name = "Calendário", description = "Prazos de tarefas de todos os projetos da organização")
public class CalendarController {

    private final CalendarService calendarService;

    @GetMapping("/tasks")
    @Operation(summary = "Listar tarefas com prazo dentro de um intervalo de datas")
    public ResponseEntity<ApiResponse<List<CalendarTaskResponse>>> listTasksInRange(
            @PathVariable UUID orgId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end,
            @AuthenticationPrincipal String userId) {

        List<CalendarTaskResponse> tasks = calendarService.listTasksInRange(
            orgId, UUID.fromString(userId), start, end);
        return ResponseEntity.ok(ApiResponse.ok(tasks));
    }
}
