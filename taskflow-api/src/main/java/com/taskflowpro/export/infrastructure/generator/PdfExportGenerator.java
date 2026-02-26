package com.taskflowpro.export.infrastructure.generator;

import com.itextpdf.commons.exceptions.ITextException;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.UnitValue;
import com.taskflowpro.export.application.port.out.ExportFileGeneratorPort;
import com.taskflowpro.task.domain.entity.Task;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.util.List;

@Component("pdfExportGenerator")
public class PdfExportGenerator implements ExportFileGeneratorPort {

    @Override
    public GeneratedFile generate(List<Task> tasks, String fileName) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        try (PdfWriter writer = new PdfWriter(out);
             PdfDocument pdf = new PdfDocument(writer);
             Document document = new Document(pdf)) {

            document.add(new Paragraph("Relatório de Tarefas")
                .setBold().setFontSize(16).setMarginBottom(12));

            float[] widths = {80f, 200f, 80f, 80f, 120f, 80f};
            Table table = new Table(UnitValue.createPercentArray(widths)).useAllAvailableWidth();

            for (String header : new String[]{"ID", "Título", "Status", "Prioridade", "Responsável", "Vencimento"}) {
                table.addHeaderCell(new Cell().add(new Paragraph(header).setBold()));
            }

            for (Task task : tasks) {
                String assigneeName = task.getAssignee() != null
                    ? task.getAssignee().getFirstName() + " " + task.getAssignee().getLastName()
                    : "-";

                table.addCell(task.getId().toString().substring(0, 8) + "...");
                table.addCell(task.getTitle());
                table.addCell(task.getStatus() != null ? task.getStatus().name() : "-");
                table.addCell(task.getPriority() != null ? task.getPriority().name() : "-");
                table.addCell(assigneeName);
                table.addCell(task.getDueDate() != null ? task.getDueDate().toString() : "-");
            }

            document.add(table);
            document.add(new Paragraph("Total: " + tasks.size() + " tarefa(s)")
                .setMarginTop(8).setFontSize(9).setItalic());
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Erro de I/O ao gerar PDF", e);
        } catch (ITextException e) {
            throw new IllegalStateException("Erro do iText ao gerar PDF", e);
        }

        return new GeneratedFile(out.toByteArray(), "application/pdf", fileName);
    }
}
