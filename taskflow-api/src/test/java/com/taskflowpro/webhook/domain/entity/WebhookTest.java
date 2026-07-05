package com.taskflowpro.webhook.domain.entity;

import com.taskflowpro.webhook.domain.enums.WebhookStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Webhook")
class WebhookTest {

    @Nested
    @DisplayName("onPersist")
    class OnPersist {

        @Test
        @DisplayName("preenche createdAt, updatedAt e status com defaults quando nulos")
        void preenchePadroesQuandoNulos() {
            Webhook webhook = Webhook.builder().status(null).build();

            ReflectionTestUtils.invokeMethod(webhook, "onPersist");

            assertThat(webhook.getCreatedAt()).isNotNull();
            assertThat(webhook.getUpdatedAt()).isNotNull();
            assertThat(webhook.getStatus()).isEqualTo(WebhookStatus.ACTIVE);
        }

        @Test
        @DisplayName("preserva createdAt, updatedAt e status quando já informados")
        void preservaValoresQuandoJaInformados() {
            Instant createdAt = Instant.EPOCH;
            Instant updatedAt = Instant.EPOCH.plusSeconds(10);
            Webhook webhook = Webhook.builder()
                .createdAt(createdAt)
                .updatedAt(updatedAt)
                .status(WebhookStatus.DISABLED)
                .build();

            ReflectionTestUtils.invokeMethod(webhook, "onPersist");

            assertThat(webhook.getCreatedAt()).isEqualTo(createdAt);
            assertThat(webhook.getUpdatedAt()).isEqualTo(updatedAt);
            assertThat(webhook.getStatus()).isEqualTo(WebhookStatus.DISABLED);
        }
    }

    @Nested
    @DisplayName("onUpdate")
    class OnUpdate {

        @Test
        @DisplayName("atualiza updatedAt")
        void atualizaUpdatedAt() {
            Webhook webhook = Webhook.builder().updatedAt(Instant.EPOCH).build();

            ReflectionTestUtils.invokeMethod(webhook, "onUpdate");

            assertThat(webhook.getUpdatedAt()).isAfter(Instant.EPOCH);
        }
    }

    @Nested
    @DisplayName("getEventList / setEventList")
    class EventList {

        @Test
        @DisplayName("retorna lista vazia quando events é nulo")
        void retornaListaVaziaQuandoNulo() {
            Webhook webhook = Webhook.builder().events(null).build();

            assertThat(webhook.getEventList()).isEmpty();
        }

        @Test
        @DisplayName("retorna lista vazia quando events está em branco")
        void retornaListaVaziaQuandoEmBranco() {
            Webhook webhook = Webhook.builder().events("   ").build();

            assertThat(webhook.getEventList()).isEmpty();
        }

        @Test
        @DisplayName("separa eventos por vírgula")
        void separaEventosPorVirgula() {
            Webhook webhook = Webhook.builder().events("task.created,task.updated,task.deleted").build();

            assertThat(webhook.getEventList())
                .containsExactly("task.created", "task.updated", "task.deleted");
        }

        @Test
        @DisplayName("junta a lista de eventos em uma string separada por vírgula")
        void juntaListaEmString() {
            Webhook webhook = Webhook.builder().build();

            webhook.setEventList(List.of("task.created", "task.updated"));

            assertThat(webhook.getEvents()).isEqualTo("task.created,task.updated");
        }
    }

    @Nested
    @DisplayName("listensTo")
    class ListensTo {

        @Test
        @DisplayName("retorna true quando o webhook escuta o evento informado")
        void retornaTrueQuandoEscutaEvento() {
            Webhook webhook = Webhook.builder().events("task.created,task.updated").build();

            assertThat(webhook.listensTo("task.created")).isTrue();
        }

        @Test
        @DisplayName("retorna false quando o webhook não escuta o evento informado")
        void retornaFalseQuandoNaoEscutaEvento() {
            Webhook webhook = Webhook.builder().events("task.created").build();

            assertThat(webhook.listensTo("task.deleted")).isFalse();
        }
    }

    @Nested
    @DisplayName("disable")
    class Disable {

        @Test
        @DisplayName("altera status para DISABLED")
        void alteraStatusParaDisabled() {
            Webhook webhook = Webhook.builder().status(WebhookStatus.ACTIVE).build();

            webhook.disable();

            assertThat(webhook.getStatus()).isEqualTo(WebhookStatus.DISABLED);
        }
    }

    @Nested
    @DisplayName("markFailed")
    class MarkFailed {

        @Test
        @DisplayName("altera status para FAILED")
        void alteraStatusParaFailed() {
            Webhook webhook = Webhook.builder().status(WebhookStatus.ACTIVE).build();

            webhook.markFailed();

            assertThat(webhook.getStatus()).isEqualTo(WebhookStatus.FAILED);
        }
    }
}
