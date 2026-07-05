package com.taskflowpro.export.domain.entity;

import com.taskflowpro.export.domain.enums.ExportFormat;
import com.taskflowpro.export.domain.enums.ExportStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Export")
class ExportTest {

    @Nested
    @DisplayName("onPersist")
    class OnPersist {

        @Test
        @DisplayName("preenche createdAt e status com defaults quando nulos")
        void preenchePadroesQuandoNulos() {
            Export export = Export.builder().status(null).build();

            ReflectionTestUtils.invokeMethod(export, "onPersist");

            assertThat(export.getCreatedAt()).isNotNull();
            assertThat(export.getStatus()).isEqualTo(ExportStatus.PENDING);
        }

        @Test
        @DisplayName("preserva createdAt e status quando já informados")
        void preservaValoresQuandoJaInformados() {
            Instant createdAt = Instant.EPOCH;
            Export export = Export.builder()
                .createdAt(createdAt)
                .status(ExportStatus.DONE)
                .build();

            ReflectionTestUtils.invokeMethod(export, "onPersist");

            assertThat(export.getCreatedAt()).isEqualTo(createdAt);
            assertThat(export.getStatus()).isEqualTo(ExportStatus.DONE);
        }
    }

    @Nested
    @DisplayName("markProcessing")
    class MarkProcessing {

        @Test
        @DisplayName("atualiza status para PROCESSING e preenche startedAt")
        void atualizaStatusEStartedAt() {
            Export export = Export.builder().format(ExportFormat.CSV).build();

            export.markProcessing();

            assertThat(export.getStatus()).isEqualTo(ExportStatus.PROCESSING);
            assertThat(export.getStartedAt()).isNotNull();
        }
    }

    @Nested
    @DisplayName("markDone")
    class MarkDone {

        @Test
        @DisplayName("atualiza status, storageKey, fileName, rowCount, completedAt e expiresAt")
        void atualizaCamposDeConclusao() {
            Export export = Export.builder().format(ExportFormat.CSV).build();
            Instant expiresAt = Instant.now().plusSeconds(3600);

            export.markDone("orgId/exports/id.csv", "tarefas.csv", 42, expiresAt);

            assertThat(export.getStatus()).isEqualTo(ExportStatus.DONE);
            assertThat(export.getStorageKey()).isEqualTo("orgId/exports/id.csv");
            assertThat(export.getFileName()).isEqualTo("tarefas.csv");
            assertThat(export.getRowCount()).isEqualTo(42);
            assertThat(export.getExpiresAt()).isEqualTo(expiresAt);
            assertThat(export.getCompletedAt()).isNotNull();
        }
    }

    @Nested
    @DisplayName("markFailed")
    class MarkFailed {

        @Test
        @DisplayName("atualiza status para FAILED e preenche errorMessage e completedAt")
        void atualizaCamposDeFalha() {
            Export export = Export.builder().format(ExportFormat.CSV).build();

            export.markFailed("Erro ao gerar arquivo");

            assertThat(export.getStatus()).isEqualTo(ExportStatus.FAILED);
            assertThat(export.getErrorMessage()).isEqualTo("Erro ao gerar arquivo");
            assertThat(export.getCompletedAt()).isNotNull();
        }
    }

    @Nested
    @DisplayName("isExpired")
    class IsExpired {

        @Test
        @DisplayName("retorna true quando expiresAt já passou")
        void retornaTrueQuandoExpiresAtJaPassou() {
            Export export = Export.builder()
                .expiresAt(Instant.now().minus(1, ChronoUnit.HOURS))
                .build();

            assertThat(export.isExpired()).isTrue();
        }

        @Test
        @DisplayName("retorna false quando expiresAt ainda não chegou")
        void retornaFalseQuandoExpiresAtNoFuturo() {
            Export export = Export.builder()
                .expiresAt(Instant.now().plus(1, ChronoUnit.HOURS))
                .build();

            assertThat(export.isExpired()).isFalse();
        }

        @Test
        @DisplayName("retorna false quando expiresAt é nulo")
        void retornaFalseQuandoExpiresAtNulo() {
            Export export = Export.builder().expiresAt(null).build();

            assertThat(export.isExpired()).isFalse();
        }
    }

    @Nested
    @DisplayName("isDownloadable")
    class IsDownloadable {

        @Test
        @DisplayName("retorna true quando DONE, não expirado e com storageKey")
        void retornaTrueQuandoElegivel() {
            Export export = Export.builder()
                .status(ExportStatus.DONE)
                .expiresAt(Instant.now().plus(1, ChronoUnit.HOURS))
                .storageKey("orgId/exports/id.csv")
                .build();

            assertThat(export.isDownloadable()).isTrue();
        }

        @Test
        @DisplayName("retorna false quando status não é DONE")
        void retornaFalseQuandoStatusNaoEhDone() {
            Export export = Export.builder()
                .status(ExportStatus.PROCESSING)
                .expiresAt(Instant.now().plus(1, ChronoUnit.HOURS))
                .storageKey("orgId/exports/id.csv")
                .build();

            assertThat(export.isDownloadable()).isFalse();
        }

        @Test
        @DisplayName("retorna false quando já expirou")
        void retornaFalseQuandoExpirado() {
            Export export = Export.builder()
                .status(ExportStatus.DONE)
                .expiresAt(Instant.now().minus(1, ChronoUnit.HOURS))
                .storageKey("orgId/exports/id.csv")
                .build();

            assertThat(export.isDownloadable()).isFalse();
        }

        @Test
        @DisplayName("retorna false quando storageKey é nulo")
        void retornaFalseQuandoStorageKeyNulo() {
            Export export = Export.builder()
                .status(ExportStatus.DONE)
                .expiresAt(Instant.now().plus(1, ChronoUnit.HOURS))
                .storageKey(null)
                .build();

            assertThat(export.isDownloadable()).isFalse();
        }
    }
}
