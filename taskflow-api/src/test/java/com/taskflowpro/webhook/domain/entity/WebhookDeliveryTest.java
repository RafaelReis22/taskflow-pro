package com.taskflowpro.webhook.domain.entity;

import com.taskflowpro.webhook.domain.enums.WebhookDeliveryStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("WebhookDelivery")
class WebhookDeliveryTest {

    @Nested
    @DisplayName("onPersist")
    class OnPersist {

        @Test
        @DisplayName("preenche createdAt e status com defaults quando nulos")
        void preenchePadroesQuandoNulos() {
            WebhookDelivery delivery = WebhookDelivery.builder().status(null).build();

            ReflectionTestUtils.invokeMethod(delivery, "onPersist");

            assertThat(delivery.getCreatedAt()).isNotNull();
            assertThat(delivery.getStatus()).isEqualTo(WebhookDeliveryStatus.PENDING);
        }

        @Test
        @DisplayName("preserva createdAt e status quando já informados")
        void preservaValoresQuandoJaInformados() {
            Instant createdAt = Instant.EPOCH;
            WebhookDelivery delivery = WebhookDelivery.builder()
                .createdAt(createdAt)
                .status(WebhookDeliveryStatus.SUCCESS)
                .build();

            ReflectionTestUtils.invokeMethod(delivery, "onPersist");

            assertThat(delivery.getCreatedAt()).isEqualTo(createdAt);
            assertThat(delivery.getStatus()).isEqualTo(WebhookDeliveryStatus.SUCCESS);
        }
    }

    @Nested
    @DisplayName("recordSuccess")
    class RecordSuccess {

        @Test
        @DisplayName("atualiza status para SUCCESS e incrementa tentativas")
        void atualizaCamposDeSucesso() {
            WebhookDelivery delivery = WebhookDelivery.builder().attempts(1).build();

            delivery.recordSuccess(200, "{\"ok\":true}");

            assertThat(delivery.getStatus()).isEqualTo(WebhookDeliveryStatus.SUCCESS);
            assertThat(delivery.getResponseCode()).isEqualTo(200);
            assertThat(delivery.getResponseBody()).isEqualTo("{\"ok\":true}");
            assertThat(delivery.getAttempts()).isEqualTo(2);
            assertThat(delivery.getDeliveredAt()).isNotNull();
            assertThat(delivery.getLastAttemptAt()).isNotNull();
        }
    }

    @Nested
    @DisplayName("recordFailure")
    class RecordFailure {

        @Test
        @DisplayName("marca como RETRYING quando tentativas ainda não atingiram o limite")
        void marcaRetryingAbaixoDoLimite() {
            WebhookDelivery delivery = WebhookDelivery.builder().attempts(1).build();

            delivery.recordFailure(500, "erro interno");

            assertThat(delivery.getAttempts()).isEqualTo(2);
            assertThat(delivery.getStatus()).isEqualTo(WebhookDeliveryStatus.RETRYING);
            assertThat(delivery.getResponseCode()).isEqualTo(500);
            assertThat(delivery.getResponseBody()).isEqualTo("erro interno");
            assertThat(delivery.getLastAttemptAt()).isNotNull();
        }

        @Test
        @DisplayName("marca como FAILED ao atingir a terceira tentativa")
        void marcaFailedNaTerceiraTentativa() {
            WebhookDelivery delivery = WebhookDelivery.builder().attempts(2).build();

            delivery.recordFailure(500, "erro interno");

            assertThat(delivery.getAttempts()).isEqualTo(3);
            assertThat(delivery.getStatus()).isEqualTo(WebhookDeliveryStatus.FAILED);
        }

        @Test
        @DisplayName("marca como FAILED quando já ultrapassou o limite de tentativas")
        void marcaFailedAcimaDoLimite() {
            WebhookDelivery delivery = WebhookDelivery.builder().attempts(5).build();

            delivery.recordFailure(null, null);

            assertThat(delivery.getAttempts()).isEqualTo(6);
            assertThat(delivery.getStatus()).isEqualTo(WebhookDeliveryStatus.FAILED);
            assertThat(delivery.getResponseCode()).isNull();
            assertThat(delivery.getResponseBody()).isNull();
        }
    }
}
