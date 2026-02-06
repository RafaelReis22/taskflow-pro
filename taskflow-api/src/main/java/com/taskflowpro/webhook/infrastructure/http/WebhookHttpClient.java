package com.taskflowpro.webhook.infrastructure.http;

import com.taskflowpro.webhook.application.port.out.WebhookHttpClientPort;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Component
@RequiredArgsConstructor
public class WebhookHttpClient implements WebhookHttpClientPort {

    private static final String HMAC_ALGO = "HmacSHA256";
    private static final String SIGNATURE_HEADER = "X-TaskFlow-Signature";
    private static final String EVENT_HEADER = "X-TaskFlow-Event";

    private final RestClient restClient;

    @Override
    public WebhookHttpClientPort.DeliveryResult send(String url, String secret, String eventType, String payload) {
        String signature = computeSignature(secret, payload);

        try {
            var response = restClient.post()
                .uri(url)
                .contentType(MediaType.APPLICATION_JSON)
                .header(SIGNATURE_HEADER, "sha256=" + signature)
                .header(EVENT_HEADER, eventType)
                .body(payload)
                .retrieve()
                .toEntity(String.class);

            boolean success = response.getStatusCode().is2xxSuccessful();
            int statusCode = response.getStatusCode().value();
            return new WebhookHttpClientPort.DeliveryResult(success, statusCode, response.getBody());
        } catch (Exception e) {
            return new WebhookHttpClientPort.DeliveryResult(false, null, e.getMessage());
        }
    }

    private String computeSignature(String secret, String payload) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGO);
            SecretKeySpec keySpec = new SecretKeySpec(
                secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGO);
            mac.init(keySpec);
            byte[] hmac = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hmac);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("Falha ao calcular assinatura HMAC", e);
        }
    }

}
