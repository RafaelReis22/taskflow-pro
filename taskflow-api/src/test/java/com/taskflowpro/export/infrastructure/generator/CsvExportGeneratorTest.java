package com.taskflowpro.export.infrastructure.generator;

import com.taskflowpro.export.application.port.out.ExportFileGeneratorPort.GeneratedFile;
import com.taskflowpro.task.domain.entity.Task;
import com.taskflowpro.task.domain.enums.TaskPriority;
import com.taskflowpro.task.domain.enums.TaskStatus;
import com.taskflowpro.user.domain.entity.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("CsvExportGenerator")
class CsvExportGeneratorTest {

    private final CsvExportGenerator generator = new CsvExportGenerator();

    @Nested
    @DisplayName("generate")
    class Generate {

        @Test
        @DisplayName("gera CSV com cabeçalho e linha completa para tarefa com todos os campos")
        void deveGerarCsvComTarefaCompleta() {
            User assignee = User.builder().id(UUID.randomUUID())
                .firstName("Ana").lastName("Souza").build();
            Task task = Task.builder()
                .id(UUID.randomUUID())
                .title("Corrigir bug")
                .status(TaskStatus.IN_PROGRESS)
                .priority(TaskPriority.HIGH)
                .assignee(assignee)
                .dueDate(LocalDate.of(2026, 8, 1))
                .estimatedHours(new BigDecimal("4.50"))
                .actualHours(new BigDecimal("2.00"))
                .createdAt(Instant.parse("2026-01-01T10:00:00Z"))
                .build();

            GeneratedFile file = generator.generate(List.of(task), "tarefas.csv");

            String csv = new String(file.content(), StandardCharsets.UTF_8);
            assertThat(file.mimeType()).isEqualTo("text/csv");
            assertThat(file.fileName()).isEqualTo("tarefas.csv");
            assertThat(csv).contains("ID,Título,Status,Prioridade,Responsável");
            assertThat(csv).contains("Corrigir bug");
            assertThat(csv).contains("IN_PROGRESS");
            assertThat(csv).contains("HIGH");
            assertThat(csv).contains("Ana Souza");
            assertThat(csv).contains("2026-08-01");
            assertThat(csv).contains("4.50");
            assertThat(csv).contains("2.00");
        }

        @Test
        @DisplayName("gera CSV com campos vazios quando tarefa não tem responsável, prazo ou horas")
        void deveGerarCsvComCamposVaziosParaTarefaMinima() {
            Task task = Task.builder()
                .id(UUID.randomUUID())
                .title("Tarefa simples")
                .build();

            GeneratedFile file = generator.generate(List.of(task), "tarefas.csv");

            String csv = new String(file.content(), StandardCharsets.UTF_8);
            assertThat(csv).contains("Tarefa simples");
        }

        @Test
        @DisplayName("gera CSV apenas com cabeçalho quando não há tarefas")
        void deveGerarCsvSemLinhasQuandoListaVazia() {
            GeneratedFile file = generator.generate(List.of(), "vazio.csv");

            String csv = new String(file.content(), StandardCharsets.UTF_8);
            assertThat(csv.trim()).isEqualTo(
                "ID,Título,Status,Prioridade,Responsável,Data de Vencimento,Horas Estimadas,Horas Realizadas,Criado em");
        }
    }
}
