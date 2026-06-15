package com.taskflowpro.nfse.application.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflowpro.nfse.domain.entity.NfseEmission;
import com.taskflowpro.nfse.infrastructure.persistence.NfseEmissionJpaRepository;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class NfseService {

    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_EMITTED = "EMITTED";
    private static final String STATUS_ERROR = "ERROR";
    private static final String STATUS_SKIPPED = "SKIPPED";
    private static final String CODIGO_MUNICIPIO_SP = "3550308";
    private static final double ALIQUOTA_ISS = 2.0;
    private static final String ITEM_LISTA_SERVICO = "01.07";
    private static final String CODIGO_TRIBUTACAO = "01.07.00 / 00107";
    private static final String DISCRIMINACAO =
        "Assinatura do TaskFlow Pro — Software como Serviço (SaaS) de gerenciamento de projetos e tarefas.";
    private static final int NATUREZA_OPERACAO = 1;
    private static final int HTTP_STATUS_OK = 200;
    private static final int HTTP_STATUS_CREATED = 201;
    private static final int HTTP_STATUS_ACCEPTED = 202;
    private static final double CENTAVOS_PARA_REAIS = 100.0;

    private final NfseEmissionJpaRepository repository;
    private final ObjectMapper objectMapper;

    @Value("${focusnfe.token:}")
    private String focusNfeToken;

    @Value("${focusnfe.base-url:https://homologacao.focusnfe.com.br/v2}")
    private String baseUrl;

    @Value("${focusnfe.prestador-cnpj:}")
    private String prestadorCnpj;

    @Value("${focusnfe.prestador-inscricao-municipal:}")
    private String prestadorInscricaoMunicipal;

    @Value("${focusnfe.enabled:false}")
    private boolean enabled;

    @Async
    public void emitirNfse(UUID orgId, String stripeInvoiceId, long amountCents,
                            String cnpjTomador, String razaoSocial) {
        if (repository.existsByStripeInvoiceId(stripeInvoiceId)) {
            log.debug("NFS-e já processada para invoice {}", stripeInvoiceId);
            return;
        }

        NfseEmission emission = NfseEmission.builder()
                .orgId(orgId)
                .stripeInvoiceId(stripeInvoiceId)
                .amountCents((int) amountCents)
                .cnpjTomador(cnpjTomador)
                .razaoSocial(razaoSocial)
                .status(STATUS_PENDING)
                .build();
        repository.save(emission);

        if (!enabled || focusNfeToken.isBlank() || prestadorCnpj.isBlank()) {
            log.warn("NFS-e desabilitada ou credenciais não configuradas — SKIPPED para invoice {}", stripeInvoiceId);
            emission.setStatus(STATUS_SKIPPED);
            emission.setErrorMessage("focusnfe.enabled=false ou credenciais não configuradas");
            repository.save(emission);
            return;
        }

        try {
            String reference = "tfp-" + stripeInvoiceId;
            Map<String, Object> payload = buildPayload(amountCents, cnpjTomador, razaoSocial);
            String json = objectMapper.writeValueAsString(payload);

            HttpClient client = HttpClient.newHttpClient();
            String credentials = Base64.getEncoder()
                    .encodeToString((focusNfeToken + ":").getBytes(StandardCharsets.UTF_8));

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/nfse?ref=" + reference))
                    .header("Authorization", "Basic " + credentials)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            log.info("Focus NFe response status={} invoiceId={}", response.statusCode(), stripeInvoiceId);

            if (isSuccess(response.statusCode())) {
                emission.setStatus(STATUS_EMITTED);
                emission.setFocusNfeId(reference);
                emission.setEmittedAt(Instant.now());
            } else {
                emission.setStatus(STATUS_ERROR);
                emission.setErrorMessage("HTTP " + response.statusCode() + ": " + response.body());
                log.error("Erro Focus NFe: {} — {}", response.statusCode(), response.body());
            }
        } catch (Exception ex) {
            log.error("Exceção ao emitir NFS-e invoice {}: {}", stripeInvoiceId, ex.getMessage(), ex);
            emission.setStatus(STATUS_ERROR);
            emission.setErrorMessage(ex.getMessage());
        }

        repository.save(emission);
    }

    private boolean isSuccess(int statusCode) {
        return statusCode == HTTP_STATUS_OK
            || statusCode == HTTP_STATUS_CREATED
            || statusCode == HTTP_STATUS_ACCEPTED;
    }

    private Map<String, Object> buildPayload(long amountCents, String cnpjTomador, String razaoSocial) {
        double valorServicos = amountCents / CENTAVOS_PARA_REAIS;

        Map<String, Object> prestador = new HashMap<>();
        prestador.put("cnpj", prestadorCnpj);
        prestador.put("inscricao_municipal", prestadorInscricaoMunicipal);
        prestador.put("codigo_municipio", CODIGO_MUNICIPIO_SP);

        Map<String, Object> servico = new HashMap<>();
        servico.put("aliquota", ALIQUOTA_ISS);
        servico.put("discriminacao", DISCRIMINACAO);
        servico.put("iss_retido", false);
        servico.put("item_lista_servico", ITEM_LISTA_SERVICO);
        servico.put("codigo_tributacao_municipio", CODIGO_TRIBUTACAO);
        servico.put("valor_servicos", valorServicos);

        Map<String, Object> payload = new HashMap<>();
        payload.put("prestador", prestador);
        payload.put("tomador", buildTomador(cnpjTomador, razaoSocial));
        payload.put("servico", servico);
        payload.put("data_emissao", LocalDate.now().toString());
        payload.put("natureza_operacao", NATUREZA_OPERACAO);
        return payload;
    }

    private Map<String, Object> buildTomador(String cnpj, String razaoSocial) {
        Map<String, Object> tomador = new HashMap<>();
        String nome = razaoSocial != null && !razaoSocial.isBlank() ? razaoSocial : "Consumidor Final";
        tomador.put("razao_social", nome);
        if (cnpj != null && !cnpj.isBlank()) {
            tomador.put("cnpj", cnpj.replaceAll("[^0-9]", ""));
        }
        return tomador;
    }

    public Optional<NfseEmission> findByStripeInvoice(String invoiceId) {
        return repository.findByStripeInvoiceId(invoiceId);
    }
}
