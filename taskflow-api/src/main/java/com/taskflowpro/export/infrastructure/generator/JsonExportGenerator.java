package com.taskflowpro.export.infrastructure.generator;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.taskflowpro.export.application.port.out.ExportFileGeneratorPort;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.task.application.dto.response.TaskResponse;
import com.taskflowpro.task.domain.entity.Task;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.List;

@Component("jsonExportGenerator")
public class JsonExportGenerator implements ExportFileGeneratorPort {

    private final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Override
    public GeneratedFile generate(List<Task> tasks, String fileName) {
        List<TaskResponse> responses = tasks.stream().map(TaskResponse::from).toList();
        try {
            byte[] content = mapper.writerWithDefaultPrettyPrinter().writeValueAsBytes(responses);
            return new GeneratedFile(content, "application/json", fileName);
        } catch (Exception e) {
            throw new BusinessException("Erro ao gerar JSON: " + e.getMessage(),
                HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}
