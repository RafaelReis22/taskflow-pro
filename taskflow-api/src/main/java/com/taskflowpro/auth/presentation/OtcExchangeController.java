package com.taskflowpro.auth.presentation;

import com.taskflowpro.auth.application.service.TokenService;
import com.taskflowpro.shared.config.AppProperties;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.shared.response.ApiResponse;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@Slf4j
@RestController
@RequestMapping("/api/v1/auth/oauth2")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "Troca de OTC por cookies de sessão")
public class OtcExchangeController {

    private static final String ACCESS_TOKEN_COOKIE = "access_token";
    private static final String REFRESH_TOKEN_COOKIE = "refresh_token";

    private final UserRepositoryPort userRepository;
    private final TokenService tokenService;
    private final AppProperties appProperties;

    @GetMapping("/exchange")
    @Operation(summary = "Troca o código OAuth2 (OTC) por cookies de autenticação")
    public ResponseEntity<ApiResponse<Void>> exchange(
            @RequestParam("code") String otc,
            HttpServletRequest request,
            HttpServletResponse response) {

        User user = userRepository.findByOauthCode(otc)
            .orElseThrow(() -> new BusinessException("Código OAuth2 inválido ou expirado", HttpStatus.UNAUTHORIZED));

        if (user.getOauthCodeExp() == null || Instant.now().isAfter(user.getOauthCodeExp())) {
            throw new BusinessException("Código OAuth2 expirado", HttpStatus.UNAUTHORIZED);
        }

        user.setOauthCode(null);
        user.setOauthCodeExp(null);
        userRepository.save(user);

        String ip = getClientIp(request);
        String deviceInfo = request.getHeader("User-Agent");
        TokenService.TokenPair tokens = tokenService.issueTokens(user, ip, deviceInfo);

        setAuthCookies(response, tokens);
        log.info("OTC trocado por sessão: userId={}", user.getId());

        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    private void setAuthCookies(HttpServletResponse response, TokenService.TokenPair tokens) {
        AppProperties.Security.Cookie cookieConfig = appProperties.getSecurity().getCookie();
        long accessMaxAge = appProperties.getJwt().getAccessTokenExpiryMinutes() * 60L;
        long refreshMaxAge = appProperties.getJwt().getRefreshTokenExpiryDays() * 86400L;

        addCookie(response, ACCESS_TOKEN_COOKIE, tokens.accessToken(), "/", (int) accessMaxAge, cookieConfig);
        addCookie(response, REFRESH_TOKEN_COOKIE, tokens.refreshToken(),
            "/api/v1/auth/refresh", (int) refreshMaxAge, cookieConfig);
    }

    private void addCookie(HttpServletResponse response, String name, String value,
                           String path, int maxAge, AppProperties.Security.Cookie cfg) {
        Cookie cookie = new Cookie(name, value);
        cookie.setHttpOnly(true);
        cookie.setSecure(cfg.isSecure());
        cookie.setPath(path);
        cookie.setMaxAge(maxAge);
        response.addCookie(cookie);

        String sameSite = cfg.getSameSite();
        String header = name + "=" + value + "; Path=" + path + "; Max-Age=" + maxAge
            + "; HttpOnly; SameSite=" + sameSite
            + (cfg.isSecure() ? "; Secure" : "");
        response.addHeader("Set-Cookie", header);
    }

    private String getClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
