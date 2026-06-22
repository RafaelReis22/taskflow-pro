package com.taskflowpro.nfse.application.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflowpro.nfse.application.port.out.NfseEmissionRepositoryPort;
import com.taskflowpro.nfse.domain.entity.NfseEmission;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("NfseService")
class NfseServiceTest {

    @Mock
    private NfseEmissionRepositoryPort repository;

    @InjectMocks
    private NfseService nfseService;

    private void configureService(boolean enabled, String token) {
        ReflectionTestUtils.setField(nfseService, "enabled", enabled);
        ReflectionTestUtils.setField(nfseService, "focusNfeToken", token);
        ReflectionTestUtils.setField(nfseService, "prestadorCnpj", "");
        ReflectionTestUtils.setField(nfseService, "prestadorInscricaoMunicipal", "");
        ReflectionTestUtils.setField(nfseService, "baseUrl", "https://homologacao.focusnfe.com.br/v2");
        ReflectionTestUtils.setField(nfseService, "objectMapper", new ObjectMapper());
    }

    @Nested
    @DisplayName("emitirNfse")
    class EmitirNfse {

        @Test
        @DisplayName("deve salvar emissão com status SKIPPED quando desabilitado")
        void deveSalvarSkippedQuandoDesabilitado() {
            configureService(false, "");
            UUID orgId = UUID.randomUUID();

            when(repository.existsByStripeInvoiceId("inv_123")).thenReturn(false);
            when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            nfseService.emitirNfse(orgId, "inv_123", 9900L, "12345678000195", "ACME LTDA");

            ArgumentCaptor<NfseEmission> captor = ArgumentCaptor.forClass(NfseEmission.class);
            verify(repository, times(2)).save(captor.capture());

            NfseEmission last = captor.getAllValues().get(1);
            assertThat(last.getStatus()).isEqualTo("SKIPPED");
            assertThat(last.getErrorMessage()).contains("focusnfe.enabled=false");
        }

        @Test
        @DisplayName("deve salvar emissão com status SKIPPED quando token está em branco")
        void deveSalvarSkippedQuandoTokenEmBranco() {
            configureService(true, "");
            UUID orgId = UUID.randomUUID();

            when(repository.existsByStripeInvoiceId("inv_456")).thenReturn(false);
            when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            nfseService.emitirNfse(orgId, "inv_456", 4900L, null, null);

            ArgumentCaptor<NfseEmission> captor = ArgumentCaptor.forClass(NfseEmission.class);
            verify(repository, times(2)).save(captor.capture());

            assertThat(captor.getAllValues().get(1).getStatus()).isEqualTo("SKIPPED");
        }

        @Test
        @DisplayName("deve ignorar invoice já processada")
        void deveIgnorarInvoiceJaProcessada() {
            configureService(false, "");
            UUID orgId = UUID.randomUUID();

            when(repository.existsByStripeInvoiceId("inv_dup")).thenReturn(true);

            nfseService.emitirNfse(orgId, "inv_dup", 9900L, null, null);

            verify(repository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("findByStripeInvoice")
    class FindByStripeInvoice {

        @Test
        @DisplayName("deve delegar busca ao repositório")
        void deveDelegarBuscaAoRepositorio() {
            NfseEmission emission = NfseEmission.builder()
                .id(UUID.randomUUID())
                .stripeInvoiceId("inv_789")
                .status("EMITTED")
                .build();

            when(repository.findByStripeInvoiceId("inv_789")).thenReturn(Optional.of(emission));

            Optional<NfseEmission> result = nfseService.findByStripeInvoice("inv_789");

            assertThat(result).isPresent();
            assertThat(result.get().getStatus()).isEqualTo("EMITTED");
        }

        @Test
        @DisplayName("deve retornar vazio quando invoice não existe")
        void deveRetornarVazioQuandoNaoExiste() {
            when(repository.findByStripeInvoiceId("inv_nope")).thenReturn(Optional.empty());

            Optional<NfseEmission> result = nfseService.findByStripeInvoice("inv_nope");

            assertThat(result).isEmpty();
        }
    }
}
