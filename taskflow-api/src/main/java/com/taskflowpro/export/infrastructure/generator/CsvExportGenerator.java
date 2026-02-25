package com.taskflowpro.export.infrastructure.generator;

import com.taskflowpro.export.application.port.out.ExportFileGeneratorPort;
import com.taskflowpro.task.domain.entity.Task;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.StringWriter;
import java.util.List;

@Component("csvExportGenerator")
public class CsvExportGenerator implements ExportFileGeneratorPort {

    private static final String[] HEADERS = {
        "ID", "Título", "Status", "Prioridade", "Responsável",
        "Data de Vencimento", "Horas Estimadas", "Horas Realizadas", "Criado em"
    };

    @Override
    public GeneratedFile generate(List<Task> tasks, String fileName) {
        StringWriter out = new StringWriter();
        CSVFormat format = CSVFormat.DEFAULT.builder()
            .setHeader(HEADERS)
            .build();

        try (CSVPrinter printer = new CSVPrinter(out, format)) {
            for (Task task : tasks) {
                printer.printRecord(
                    task.getId(),
                    task.getTitle(),
                    task.getStatus() != null ? task.getStatus().name() : "",
                    task.getPriority() != null ? task.getPriority().name() : "",
                    task.getAssignee() != null
                        ? task.getAssignee().getFirstName() + " " + task.getAssignee().getLastName()
                        : "",
                    task.getDueDate() != null ? task.getDueDate().toString() : "",
                    task.getEstimatedHours() != null ? task.getEstimatedHours().toPlainString() : "",
                    task.getActualHours() != null ? task.getActualHours().toPlainString() : "",
                    task.getCreatedAt() != null ? task.getCreatedAt().toString() : ""
                );
            }
        } catch (IOException e) {
            throw new IllegalStateException("Erro ao gerar CSV", e);
        }

        return new GeneratedFile(
            out.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8),
            "text/csv",
            fileName
        );
    }
}
