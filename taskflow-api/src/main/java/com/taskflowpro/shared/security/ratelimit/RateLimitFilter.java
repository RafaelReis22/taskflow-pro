package com.taskflowpro.shared.security.ratelimit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflowpro.shared.config.AppProperties;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final Logger LOG = LoggerFactory.getLogger(RateLimitFilter.class);

    private final AppProperties.Security.RateLimit config;
    private final ObjectMapper mapper;
    private final Map<String, Bucket> loginBuckets = new ConcurrentHashMap<>();
    private final Map<String, Bucket> apiBuckets = new ConcurrentHashMap<>();

    public RateLimitFilter(AppProperties appProperties, ObjectMapper mapper) {
        this.config = appProperties.getSecurity().getRateLimit();
        this.mapper = mapper;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain chain) throws ServletException, IOException {

        String clientKey = resolveClientKey(request);
        boolean isLoginEndpoint = request.getRequestURI().equals("/api/v1/auth/login");

        Bucket bucket = isLoginEndpoint
            ? loginBuckets.computeIfAbsent(clientKey, k -> buildBucket(config.getLogin()))
            : apiBuckets.computeIfAbsent(clientKey, k -> buildBucket(config.getApi()));

        if (bucket.tryConsume(1)) {
            chain.doFilter(request, response);
        } else {
            LOG.warn("Rate limit excedido: client={} uri={}", clientKey, request.getRequestURI());
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            String message = "Muitas tentativas em pouco tempo. Aguarde um momento e tente novamente.";
            response.getWriter().write(mapper.writeValueAsString(
                Map.of("message", message, "status", 429)
            ));
        }
    }

    private Bucket buildBucket(AppProperties.Security.RateLimit.Bucket cfg) {
        Bandwidth limit = Bandwidth.builder()
            .capacity(cfg.getCapacity())
            .refillGreedy(cfg.getRefillTokens(), Duration.ofMinutes(cfg.getRefillPeriodMinutes()))
            .build();
        return Bucket.builder().addLimit(limit).build();
    }

    private String resolveClientKey(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
