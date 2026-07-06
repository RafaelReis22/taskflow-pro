package com.taskflowpro.export.infrastructure.generator;

import com.taskflowpro.export.application.port.out.ExportFileGeneratorPort.GeneratedFile;
import com.taskflowpro.task.domain.entity.Task;
import com.taskflowpro.task.domain.enums.TaskPriority;
import com.taskflowpro.task.domain.enums.TaskStatus;
import com.taskflowpro.user.domain.entity.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("PdfExportGenerator")
class PdfExportGeneratorTest {

    private final PdfExportGenerator generator = new PdfExportGenerator();

    @Nested
    @DisplayName("generate")
    class Generate {

        @Test
        @DisplayName("gera PDF válido com uma tarefa completa")
        void deveGerarPdfComTarefaCompleta() {
            User assignee = User.builder().id(UUID.randomUUID())
                .firstName("Bruno").lastName("Lima").build();
            Task task = Task.builder()
                .id(UUID.randomUUID())
                .title("Revisar PR")
                .status(TaskStatus.IN_REVIEW)
                .priority(TaskPriority.URGENT)
                .assignee(assignee)
                .dueDate(LocalDate.of(2026, 9, 15))
                .build();

            GeneratedFile file = generator.generate(List.of(task), "relatorio.pdf");

            assertThat(file.mimeType()).isEqualTo("application/pdf");
            assertThat(file.fileName()).isEqualTo("relatorio.pdf");
            assertThat(file.content()).isNotEmpty();
            assertThat(new String(file.content(), 0, 4, java.nio.charset.StandardCharsets.US_ASCII))
                .isEqualTo("%PDF");
        }

        @Test
        @DisplayName("gera PDF com tarefa sem responsável e sem prazo")
        void deveGerarPdfComTarefaSemResponsavelNemPrazo() {
            Task task = Task.builder()
                .id(UUID.randomUUID())
                .title("Tarefa sem responsável")
                .status(TaskStatus.TODO)
                .priority(TaskPriority.LOW)
                .build();

            GeneratedFile file = generator.generate(List.of(task), "relatorio.pdf");

            assertThat(file.content()).isNotEmpty();
        }

        @Test
        @DisplayName("gera PDF vazio (apenas cabeçalho e totalizador) quando não há tarefas")
        void deveGerarPdfSemTarefas() {
            GeneratedFile file = generator.generate(List.of(), "vazio.pdf");

            assertThat(file.content()).isNotEmpty();
            assertThat(file.mimeType()).isEqualTo("application/pdf");
        }
    }
}
