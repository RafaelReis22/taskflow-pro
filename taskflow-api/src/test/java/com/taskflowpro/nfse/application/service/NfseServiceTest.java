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

        @Test
        @DisplayName("deve salvar emissão com status ERROR quando a chamada HTTP falha")
        void deveSalvarErrorQuandoChamadaHttpFalha() {
            // Habilitado com credenciais preenchidas, mas apontando para uma porta
            // local sem servidor — força uma exceção de conexão recusada e exercita
            // o branch de tratamento de erro sem depender de rede externa.
            configureService(true, "token-fake");
            ReflectionTestUtils.setField(nfseService, "prestadorCnpj", "12345678000100");
            ReflectionTestUtils.setField(nfseService, "prestadorInscricaoMunicipal", "12345");
            ReflectionTestUtils.setField(nfseService, "baseUrl", "http://127.0.0.1:1");
            UUID orgId = UUID.randomUUID();

            when(repository.existsByStripeInvoiceId("inv_http_error")).thenReturn(false);
            when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            nfseService.emitirNfse(orgId, "inv_http_error", 9900L, "12.345.678/0001-95", "Cliente Teste");

            ArgumentCaptor<NfseEmission> captor = ArgumentCaptor.forClass(NfseEmission.class);
            verify(repository, times(2)).save(captor.capture());

            NfseEmission last = captor.getAllValues().get(1);
            assertThat(last.getStatus()).isEqualTo("ERROR");
            assertThat(last.getErrorMessage()).isNotBlank();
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
