package com.taskflowpro.auth.infrastructure.oauth2;

import com.taskflowpro.shared.security.util.TokenHashUtils;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class OAuth2AuthenticationSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private static final int OTC_EXPIRY_MINUTES = 5;

    @Value("${app.frontend-url:http://localhost:3000}")
    private String frontendUrl;

    private final UserRepositoryPort userRepository;

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) throws IOException {

        OAuth2User oauthUser = (OAuth2User) authentication.getPrincipal();
        String email = oauthUser.getAttribute("email");

        if (email == null) {
            response.sendRedirect(frontendUrl + "/auth/login?error=oauth_no_email");
            return;
        }

        User user = userRepository.findByEmailNormalized(email.toLowerCase().trim()).orElse(null);
        if (user == null) {
            response.sendRedirect(frontendUrl + "/auth/login?error=oauth_user_not_found");
            return;
        }

        String otc = TokenHashUtils.generateToken();
        user.setOauthCode(otc);
        user.setOauthCodeExp(Instant.now().plus(OTC_EXPIRY_MINUTES, ChronoUnit.MINUTES));
        userRepository.save(user);

        String callbackUrl = UriComponentsBuilder
            .fromUriString(frontendUrl + "/auth/oauth2/callback")
            .queryParam("code", otc)
            .build()
            .toUriString();

        log.debug("OAuth2 sucesso: userId={}, redirecionando para callback", user.getId());
        clearAuthenticationAttributes(request);
        response.sendRedirect(callbackUrl);
    }
}
