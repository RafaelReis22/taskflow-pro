package com.taskflowpro.nfse.application.service;

import com.taskflowpro.billing.domain.event.PaymentSucceededEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("NfseEventListener")
class NfseEventListenerTest {

    @Mock
    private NfseService nfseService;

    private NfseEventListener listener;

    @Test
    @DisplayName("delega a emissão de NFS-e ao NfseService com os dados do evento")
    void delegaEmissaoAoNfseService() {
        listener = new NfseEventListener(nfseService);
        UUID orgId = UUID.randomUUID();
        PaymentSucceededEvent event = new PaymentSucceededEvent(
            orgId, "inv_evento_1", 15900L, "12345678000195", "ACME LTDA");

        listener.onPaymentSucceeded(event);

        verify(nfseService).emitirNfse(orgId, "inv_evento_1", 15900L, "12345678000195", "ACME LTDA");
    }
}
