package com.taskflowpro.export.infrastructure.generator;

import com.taskflowpro.export.application.port.out.ExportFileGeneratorPort.GeneratedFile;
import com.taskflowpro.task.domain.entity.Task;
import com.taskflowpro.task.domain.enums.TaskPriority;
import com.taskflowpro.task.domain.enums.TaskStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("JsonExportGenerator")
class JsonExportGeneratorTest {

    private final JsonExportGenerator generator = new JsonExportGenerator();

    @Nested
    @DisplayName("generate")
    class Generate {

        @Test
        @DisplayName("gera JSON formatado com os dados da tarefa")
        void deveGerarJsonComDadosDaTarefa() {
            Task task = Task.builder()
                .id(UUID.randomUUID())
                .title("Escrever testes")
                .status(TaskStatus.TODO)
                .priority(TaskPriority.MEDIUM)
                .dueDate(LocalDate.of(2026, 10, 1))
                .build();

            GeneratedFile file = generator.generate(List.of(task), "tarefas.json");

            String json = new String(file.content(), StandardCharsets.UTF_8);
            assertThat(file.mimeType()).isEqualTo("application/json");
            assertThat(file.fileName()).isEqualTo("tarefas.json");
            assertThat(json).contains("Escrever testes");
            assertThat(json).contains("\"status\" : \"TODO\"");
            assertThat(json).contains("\"dueDate\" : [ 2026, 10, 1 ]");
        }

        @Test
        @DisplayName("gera JSON com array vazio quando não há tarefas")
        void deveGerarJsonVazioQuandoListaVazia() {
            GeneratedFile file = generator.generate(List.of(), "vazio.json");

            String json = new String(file.content(), StandardCharsets.UTF_8);
            assertThat(json.trim()).isEqualTo("[ ]");
        }
    }
}
