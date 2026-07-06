package com.taskflowpro.export.presentation;

import com.taskflowpro.export.application.dto.response.ExportResponse;
import com.taskflowpro.export.application.service.ExportService;
import com.taskflowpro.export.domain.enums.ExportFormat;
import com.taskflowpro.export.domain.enums.ExportStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ExportController")
class ExportControllerTest {

    @Mock
    private ExportService exportService;

    private ExportController controller;

    @BeforeEach
    void setUp() {
        controller = new ExportController(exportService);
    }

    private ExportResponse response(ExportFormat format, String fileName) {
        return new ExportResponse(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
            UUID.randomUUID(), format, ExportStatus.DONE, fileName, 10, null, null, null);
    }

    @Nested
    @DisplayName("request")
    class Request {

        @Test
        @DisplayName("solicita exportação e retorna status 202 Accepted")
        void deveSolicitarExportacaoERetornar202() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            ExportResponse resposta = response(ExportFormat.CSV, "tarefas.csv");
            when(exportService.requestExport(orgId, projectId, ExportFormat.CSV, userId)).thenReturn(resposta);

            ResponseEntity<ExportResponse> response =
                controller.request(orgId, projectId, ExportFormat.CSV, userId.toString());

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.ACCEPTED);
            assertThat(response.getBody()).isEqualTo(resposta);
        }
    }

    @Nested
    @DisplayName("list")
    class ListExports {

        @Test
        @DisplayName("lista as exportações do usuário na organização")
        void deveListarExportacoesDoUsuario() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            List<ExportResponse> lista = List.of(response(ExportFormat.PDF, "rel.pdf"));
            when(exportService.listMyExports(orgId, userId)).thenReturn(lista);

            ResponseEntity<List<ExportResponse>> response = controller.list(orgId, projectId, userId.toString());

            assertThat(response.getBody()).isEqualTo(lista);
        }
    }

    @Nested
    @DisplayName("status")
    class Status {

        @Test
        @DisplayName("consulta o status de uma exportação")
        void deveConsultarStatusDaExportacao() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID exportId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            ExportResponse resposta = response(ExportFormat.JSON, "dados.json");
            when(exportService.getStatus(orgId, exportId, userId)).thenReturn(resposta);

            ResponseEntity<ExportResponse> response =
                controller.status(orgId, projectId, exportId, userId.toString());

            assertThat(response.getBody()).isEqualTo(resposta);
        }
    }

    @Nested
    @DisplayName("download")
    class Download {

        @Test
        @DisplayName("configura content-type application/pdf para exportações PDF")
        void deveConfigurarContentTypePdf() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID exportId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            ExportResponse meta = response(ExportFormat.PDF, "relatorio.pdf");
            InputStream stream = new ByteArrayInputStream("pdf-bytes".getBytes());
            when(exportService.getStatus(orgId, exportId, userId)).thenReturn(meta);
            when(exportService.download(orgId, exportId, userId)).thenReturn(stream);

            ResponseEntity<InputStreamResource> response =
                controller.download(orgId, projectId, exportId, userId.toString());

            assertThat(response.getHeaders().getContentType().toString()).isEqualTo("application/pdf");
            assertThat(response.getHeaders().getContentDisposition().getFilename()).isEqualTo("relatorio.pdf");
        }

        @Test
        @DisplayName("configura content-type text/csv para exportações CSV")
        void deveConfigurarContentTypeCsv() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID exportId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            ExportResponse meta = response(ExportFormat.CSV, "tarefas.csv");
            when(exportService.getStatus(orgId, exportId, userId)).thenReturn(meta);
            when(exportService.download(orgId, exportId, userId))
                .thenReturn(new ByteArrayInputStream("csv".getBytes()));

            ResponseEntity<InputStreamResource> response =
                controller.download(orgId, projectId, exportId, userId.toString());

            assertThat(response.getHeaders().getContentType().toString()).isEqualTo("text/csv");
        }

        @Test
        @DisplayName("configura content-type application/json para exportações JSON")
        void deveConfigurarContentTypeJson() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID exportId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            ExportResponse meta = response(ExportFormat.JSON, "dados.json");
            when(exportService.getStatus(orgId, exportId, userId)).thenReturn(meta);
            when(exportService.download(orgId, exportId, userId))
                .thenReturn(new ByteArrayInputStream("{}".getBytes()));

            ResponseEntity<InputStreamResource> response =
                controller.download(orgId, projectId, exportId, userId.toString());

            assertThat(response.getHeaders().getContentType().toString()).isEqualTo("application/json");
        }

        @Test
        @DisplayName("usa nome de arquivo padrão quando fileName é nulo")
        void deveUsarNomePadraoQuandoFileNameNulo() {
            UUID orgId = UUID.randomUUID();
            UUID projectId = UUID.randomUUID();
            UUID exportId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            ExportResponse meta = response(ExportFormat.CSV, null);
            when(exportService.getStatus(orgId, exportId, userId)).thenReturn(meta);
            when(exportService.download(orgId, exportId, userId))
                .thenReturn(new ByteArrayInputStream("csv".getBytes()));

            ResponseEntity<InputStreamResource> response =
                controller.download(orgId, projectId, exportId, userId.toString());

            assertThat(response.getHeaders().getContentDisposition().getFilename())
                .isEqualTo("export-" + exportId);
        }
    }
}
