package com.taskflowpro.shared.security.apikey;

import com.taskflowpro.apikey.application.service.ApiKeyService;
import com.taskflowpro.apikey.domain.entity.ApiKey;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class ApiKeyAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer tfp_";

    private final ApiKeyService apiKeyService;

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
        // Only intercept if not already authenticated and header starts with our prefix
        String authHeader = request.getHeader("Authorization");
        return SecurityContextHolder.getContext().getAuthentication() != null
            || !StringUtils.hasText(authHeader)
            || !authHeader.startsWith(BEARER_PREFIX);
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain chain) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");
        String rawKey = authHeader.substring("Bearer ".length()).trim();

        ApiKey key = apiKeyService.authenticate(rawKey);
        if (key != null) {
            UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                    key.getUserId().toString(),
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_USER")));
            authentication.setDetails(key.getOrganizationId().toString());
            SecurityContextHolder.getContext().setAuthentication(authentication);
            apiKeyService.recordUsage(key);
        }

        chain.doFilter(request, response);
    }
}
