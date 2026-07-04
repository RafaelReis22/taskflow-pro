package com.taskflowpro.auth.presentation;

import com.taskflowpro.auth.application.dto.request.ForgotPasswordRequest;
import com.taskflowpro.auth.application.dto.request.LoginRequest;
import com.taskflowpro.auth.application.dto.request.RegisterRequest;
import com.taskflowpro.auth.application.dto.request.ResetPasswordRequest;
import com.taskflowpro.auth.application.dto.response.AuthResponse;
import com.taskflowpro.auth.application.dto.response.MessageResponse;
import com.taskflowpro.auth.application.service.AuthService;
import com.taskflowpro.auth.application.service.TokenService;
import com.taskflowpro.shared.config.AppProperties;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.shared.response.ApiResponse;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticação", description = "Registro, login e gerenciamento de sessão")
public class AuthController {

    private static final String ACCESS_TOKEN_COOKIE = "access_token";
    private static final String REFRESH_TOKEN_COOKIE = "refresh_token";

    private final AuthService authService;
    private final TokenService tokenService;
    private final AppProperties appProperties;
    private final UserRepositoryPort userRepository;

    @PostMapping("/register")
    @Operation(summary = "Registrar novo usuário")
    public ResponseEntity<ApiResponse<MessageResponse>> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest httpRequest) {

        MessageResponse response = authService.register(request, getClientIp(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @PostMapping("/login")
    @Operation(summary = "Autenticar usuário")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        String ipAddress = getClientIp(httpRequest);
        AuthResponse userInfo = authService.login(request, ipAddress);

        // toUser(userInfo) reconstruía um User falso só com id+email — o
        // isSystemAdmin (e qualquer outro campo) sempre voltava pro default
        // (false), então o token nunca carregava um papel de sistema real
        // mesmo quando o AuthResponse já mostrava o valor certo.
        com.taskflowpro.user.domain.entity.User user = userRepository.findById(userInfo.id())
            .orElseThrow(() -> new BusinessException("Usuário não encontrado", HttpStatus.UNAUTHORIZED));

        TokenService.TokenPair tokens = tokenService.issueTokens(
            user, ipAddress, httpRequest.getHeader("User-Agent"));

        setAuthCookies(httpResponse, tokens);

        return ResponseEntity.ok(ApiResponse.ok(userInfo));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Renovar access token via refresh token")
    public ResponseEntity<ApiResponse<MessageResponse>> refresh(
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        String refreshToken = extractRefreshTokenCookie(httpRequest);

        if (refreshToken == null) {
            throw new BusinessException("Refresh token ausente", HttpStatus.UNAUTHORIZED);
        }

        TokenService.TokenPair tokens = tokenService.rotateRefreshToken(
            refreshToken, getClientIp(httpRequest));

        setAuthCookies(httpResponse, tokens);

        return ResponseEntity.ok(ApiResponse.ok(new MessageResponse("Token renovado com sucesso")));
    }

    @PostMapping("/logout")
    @Operation(summary = "Encerrar sessão")
    public ResponseEntity<ApiResponse<MessageResponse>> logout(
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        String refreshToken = extractRefreshTokenCookie(httpRequest);
        tokenService.revokeRefreshToken(refreshToken, getClientIp(httpRequest));

        clearAuthCookies(httpResponse);

        return ResponseEntity.ok(ApiResponse.ok(new MessageResponse("Sessão encerrada com sucesso")));
    }

    @GetMapping("/verify-email")
    @Operation(summary = "Verificar e-mail com token")
    public ResponseEntity<ApiResponse<MessageResponse>> verifyEmail(
            @RequestParam String token) {

        MessageResponse response = authService.verifyEmail(token);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Solicitar redefinição de senha")
    public ResponseEntity<ApiResponse<MessageResponse>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request,
            HttpServletRequest httpRequest) {

        MessageResponse response = authService.forgotPassword(request, getClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Redefinir senha com token")
    public ResponseEntity<ApiResponse<MessageResponse>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request,
            HttpServletRequest httpRequest) {

        MessageResponse response = authService.resetPassword(request, getClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @GetMapping("/me")
    @Operation(summary = "Dados do usuário autenticado")
    public ResponseEntity<ApiResponse<AuthResponse>> me(
            @AuthenticationPrincipal String userId) {

        AuthResponse response = authService.getUserInfo(userId);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    private void setAuthCookies(HttpServletResponse response, TokenService.TokenPair tokens) {
        AppProperties.Security.Cookie cookieConfig = appProperties.getSecurity().getCookie();
        int accessTokenMaxAge = appProperties.getJwt().getAccessTokenExpiryMinutes() * 60;
        long refreshTokenMaxAge = appProperties.getJwt().getRefreshTokenExpiryDays() * 86400L;

        Cookie accessCookie = buildCookie(ACCESS_TOKEN_COOKIE, tokens.accessToken(),
            "/", (int) accessTokenMaxAge, cookieConfig);
        Cookie refreshCookie = buildCookie(REFRESH_TOKEN_COOKIE, tokens.refreshToken(),
            "/api/v1/auth/refresh", (int) refreshTokenMaxAge, cookieConfig);

        response.addCookie(accessCookie);
        response.addCookie(refreshCookie);

        String sameSite = cookieConfig.getSameSite();
        String accessHeader = ACCESS_TOKEN_COOKIE + "=" + tokens.accessToken()
            + "; Path=/; HttpOnly; SameSite=" + sameSite
            + (cookieConfig.isSecure() ? "; Secure" : "")
            + "; Max-Age=" + accessTokenMaxAge;
        String refreshHeader = REFRESH_TOKEN_COOKIE + "=" + tokens.refreshToken()
            + "; Path=/api/v1/auth/refresh; HttpOnly; SameSite=" + sameSite
            + (cookieConfig.isSecure() ? "; Secure" : "")
            + "; Max-Age=" + refreshTokenMaxAge;

        response.addHeader("Set-Cookie", accessHeader);
        response.addHeader("Set-Cookie", refreshHeader);
    }

    private void clearAuthCookies(HttpServletResponse response) {
        AppProperties.Security.Cookie cookieConfig = appProperties.getSecurity().getCookie();

        String expiredAccess = ACCESS_TOKEN_COOKIE + "=; Path=/; HttpOnly; SameSite="
            + cookieConfig.getSameSite() + "; Max-Age=0"
            + (cookieConfig.isSecure() ? "; Secure" : "");
        String expiredRefresh = REFRESH_TOKEN_COOKIE + "=; Path=/api/v1/auth/refresh; HttpOnly; SameSite="
            + cookieConfig.getSameSite() + "; Max-Age=0"
            + (cookieConfig.isSecure() ? "; Secure" : "");

        response.addHeader("Set-Cookie", expiredAccess);
        response.addHeader("Set-Cookie", expiredRefresh);
    }

    private Cookie buildCookie(String name, String value, String path,
                               int maxAge, AppProperties.Security.Cookie config) {
        Cookie cookie = new Cookie(name, value);
        cookie.setHttpOnly(true);
        cookie.setSecure(config.isSecure());
        cookie.setPath(path);
        cookie.setMaxAge(maxAge);
        cookie.setDomain(config.getDomain());
        return cookie;
    }

    private String extractRefreshTokenCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        return Arrays.stream(cookies)
            .filter(c -> REFRESH_TOKEN_COOKIE.equals(c.getName()))
            .map(Cookie::getValue)
            .findFirst()
            .orElse(null);
    }

    private String getClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isBlank()) {
            return xForwardedFor.split(",")[0].trim();
        }
        return Optional.ofNullable(request.getHeader("X-Real-IP"))
            .filter(ip -> !ip.isBlank())
            .orElse(request.getRemoteAddr());
    }
}
