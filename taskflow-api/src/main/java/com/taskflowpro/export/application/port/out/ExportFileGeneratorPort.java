package com.taskflowpro.export.application.port.out;

import com.taskflowpro.task.domain.entity.Task;

import java.util.List;

public interface ExportFileGeneratorPort {
    GeneratedFile generate(List<Task> tasks, String fileName);

    record GeneratedFile(byte[] content, String mimeType, String fileName) {}
}
