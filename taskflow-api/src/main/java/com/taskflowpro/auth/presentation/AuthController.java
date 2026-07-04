package com.taskflowpro.auth.presentation;

import com.taskflowpro.auth.application.dto.request.ForgotPasswordRequest;
import com.taskflowpro.auth.application.dto.request.LoginRequest;
import com.taskflowpro.auth.application.dto.request.RegisterRequest;
import com.taskflowpro.auth.application.dto.request.ResetPasswordRequest;
import com.taskflowpro.auth.application.dto.response.AuthResponse;
import com.taskflowpro.auth.application.dto.response.MessageResponse;
import com.taskflowpro.auth.application.service.AuthCookieService;
import com.taskflowpro.auth.application.service.AuthService;
import com.taskflowpro.auth.application.service.TokenService;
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

    private final AuthService authService;
    private final TokenService tokenService;
    private final AuthCookieService authCookieService;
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

        // Senha já validada, mas a conta tem MFA ativado — nenhum token é
        // emitido ainda. O frontend chama POST /auth/mfa/verify com o
        // código antes de receber sessão de verdade.
        if (userInfo.mfaRequired()) {
            return ResponseEntity.ok(ApiResponse.ok(userInfo));
        }

        // toUser(userInfo) reconstruía um User falso só com id+email — o
        // isSystemAdmin (e qualquer outro campo) sempre voltava pro default
        // (false), então o token nunca carregava um papel de sistema real
        // mesmo quando o AuthResponse já mostrava o valor certo.
        com.taskflowpro.user.domain.entity.User user = userRepository.findById(userInfo.id())
            .orElseThrow(() -> new BusinessException("Usuário não encontrado", HttpStatus.UNAUTHORIZED));

        TokenService.TokenPair tokens = tokenService.issueTokens(
            user, ipAddress, httpRequest.getHeader("User-Agent"));

        authCookieService.setAuthCookies(httpResponse, tokens);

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

        authCookieService.setAuthCookies(httpResponse, tokens);

        return ResponseEntity.ok(ApiResponse.ok(new MessageResponse("Token renovado com sucesso")));
    }

    @PostMapping("/logout")
    @Operation(summary = "Encerrar sessão")
    public ResponseEntity<ApiResponse<MessageResponse>> logout(
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        String refreshToken = extractRefreshTokenCookie(httpRequest);
        tokenService.revokeRefreshToken(refreshToken, getClientIp(httpRequest));

        authCookieService.clearAuthCookies(httpResponse);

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

    private String extractRefreshTokenCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        return Arrays.stream(cookies)
            .filter(c -> AuthCookieService.REFRESH_TOKEN_COOKIE.equals(c.getName()))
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
