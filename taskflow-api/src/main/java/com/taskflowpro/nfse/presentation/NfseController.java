package com.taskflowpro.nfse.presentation;

import com.taskflowpro.nfse.application.service.NfseService;
import com.taskflowpro.nfse.domain.entity.NfseEmission;
import com.taskflowpro.shared.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/nfse")
@RequiredArgsConstructor
public class NfseController {

    private final NfseService nfseService;

    @GetMapping("/{stripeInvoiceId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<NfseEmission>> getByInvoice(
            @PathVariable String stripeInvoiceId) {
        return nfseService.findByStripeInvoice(stripeInvoiceId)
                .map(nf -> ResponseEntity.ok(ApiResponse.ok(nf)))
                .orElse(ResponseEntity.notFound().build());
    }
}
