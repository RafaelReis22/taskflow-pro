package com.taskflowpro.shared.security.billing;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflowpro.billing.application.port.out.SubscriptionRepository;
import com.taskflowpro.billing.domain.entity.Subscription;
import com.taskflowpro.billing.domain.enums.SubscriptionStatus;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class SubscriptionGateFilter extends OncePerRequestFilter {

    private static final Logger LOG = LoggerFactory.getLogger(SubscriptionGateFilter.class);

    private final SubscriptionRepository subscriptionRepository;
    private final ObjectMapper mapper;

    public SubscriptionGateFilter(SubscriptionRepository subscriptionRepository, ObjectMapper mapper) {
        this.subscriptionRepository = subscriptionRepository;
        this.mapper = mapper;
    }

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri.startsWith("/api/v1/auth/")
            || uri.startsWith("/api/v1/billing/")
            || uri.startsWith("/actuator/")
            || uri.equals("/api/v1/invitations/preview")
            || uri.startsWith("/oauth2/")
            || uri.startsWith("/login/oauth2/");
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain chain) throws ServletException, IOException {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            chain.doFilter(request, response);
            return;
        }

        String orgId = (String) auth.getDetails();
        if (orgId == null || orgId.isBlank()) {
            chain.doFilter(request, response);
            return;
        }

        try {
            Optional<Subscription> subOpt = subscriptionRepository
                .findByOrganizationId(UUID.fromString(orgId));

            if (subOpt.isPresent()) {
                Subscription sub = subOpt.get();
                if (isBlocked(sub)) {
                    LOG.warn("Acesso bloqueado por status de cobrança: org={} status={}", orgId, sub.getStatus());
                    response.setStatus(HttpStatus.PAYMENT_REQUIRED.value());
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.getWriter().write(mapper.writeValueAsString(Map.of(
                        "status", 402,
                        "error", "Payment Required",
                        "message", mensagemBloqueio(sub)
                    )));
                    return;
                }
            }
        } catch (IllegalArgumentException e) {
            // orgId inválido — deixa passar, autenticação cuidará do resto
        }

        chain.doFilter(request, response);
    }

    private boolean isBlocked(Subscription sub) {
        if (sub.getStatus() == SubscriptionStatus.PAST_DUE) {
            return true;
        }
        if (sub.getStatus() == SubscriptionStatus.TRIALING) {
            return sub.getTrialEndsAt() != null && Instant.now().isAfter(sub.getTrialEndsAt());
        }
        if (sub.getStatus() == SubscriptionStatus.CANCELED) {
            return true;
        }
        return false;
    }

    private String mensagemBloqueio(Subscription sub) {
        return switch (sub.getStatus()) {
            case PAST_DUE -> "Pagamento pendente. Atualize sua forma de pagamento em /dashboard/billing.";
            case TRIALING -> "Seu período de trial expirou. Assine um plano para continuar.";
            case CANCELED -> "Sua assinatura foi cancelada. Reative em /dashboard/billing.";
            default -> "Acesso bloqueado. Verifique sua assinatura.";
        };
    }
}
