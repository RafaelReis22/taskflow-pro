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
import com.taskflowpro.user.domain.entity.User;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthController")
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @Mock
    private TokenService tokenService;

    @Mock
    private AuthCookieService authCookieService;

    @Mock
    private UserRepositoryPort userRepository;

    private AuthController controller;

    @BeforeEach
    void setUp() {
        controller = new AuthController(authService, tokenService, authCookieService, userRepository);
    }

    @Nested
    @DisplayName("register")
    class Register {

        @Test
        @DisplayName("retorna 201 com a mensagem do serviço")
        void retorna201() {
            RegisterRequest request = new RegisterRequest("Ana", "Silva", "ana@test.com", "Senha@123");
            when(authService.register(any(), anyString())).thenReturn(new MessageResponse("Verifique seu e-mail"));
            MockHttpServletRequest httpRequest = new MockHttpServletRequest();
            httpRequest.setRemoteAddr("127.0.0.1");

            ResponseEntity<ApiResponse<MessageResponse>> response = controller.register(request, httpRequest);

            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
            assertThat(response.getBody().getData().message()).isEqualTo("Verifique seu e-mail");
        }
    }

    @Nested
    @DisplayName("login")
    class Login {

        @Test
        @DisplayName("não emite tokens quando MFA é requerido")
        void naoEmiteTokensQuandoMfaRequerido() {
            LoginRequest request = new LoginRequest("user@test.com", "Senha@123");
            UUID userId = UUID.randomUUID();
            when(authService.login(any(), anyString())).thenReturn(AuthResponse.mfaRequired(userId));

            MockHttpServletRequest httpRequest = new MockHttpServletRequest();
            MockHttpServletResponse httpResponse = new MockHttpServletResponse();

            ResponseEntity<ApiResponse<AuthResponse>> response = controller.login(request, httpRequest, httpResponse);

            assertThat(response.getBody().getData().mfaRequired()).isTrue();
            verify(userRepository, never()).findById(any());
            verify(tokenService, never()).issueTokens(any(), anyString(), any());
            verify(authCookieService, never()).setAuthCookies(any(), any());
        }

        @Test
        @DisplayName("emite tokens e define cookies quando o login é bem-sucedido sem MFA")
        void emiteTokensQuandoLoginSemMfa() {
            LoginRequest request = new LoginRequest("user@test.com", "Senha@123");
            UUID userId = UUID.randomUUID();
            AuthResponse authResponse = AuthResponse.of(userId, "Ana", "Silva", "user@test.com", "MEMBER", true);
            when(authService.login(any(), anyString())).thenReturn(authResponse);
            User user = User.builder().id(userId).email("user@test.com").build();
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            TokenService.TokenPair tokens = new TokenService.TokenPair("a", "r", Instant.now());
            when(tokenService.issueTokens(user, "127.0.0.1", "JUnit")).thenReturn(tokens);

            MockHttpServletRequest httpRequest = new MockHttpServletRequest();
            httpRequest.setRemoteAddr("127.0.0.1");
            httpRequest.addHeader("User-Agent", "JUnit");
            MockHttpServletResponse httpResponse = new MockHttpServletResponse();

            ResponseEntity<ApiResponse<AuthResponse>> response = controller.login(request, httpRequest, httpResponse);

            assertThat(response.getBody().getData().mfaRequired()).isFalse();
            verify(authCookieService).setAuthCookies(httpResponse, tokens);
        }

        @Test
        @DisplayName("lança 401 quando o usuário autenticado não é encontrado no repositório")
        void lancaExcecaoQuandoUsuarioNaoEncontrado() {
            LoginRequest request = new LoginRequest("user@test.com", "Senha@123");
            UUID userId = UUID.randomUUID();
            AuthResponse authResponse = AuthResponse.of(userId, "Ana", "Silva", "user@test.com", "MEMBER", true);
            when(authService.login(any(), anyString())).thenReturn(authResponse);
            when(userRepository.findById(userId)).thenReturn(Optional.empty());

            MockHttpServletRequest httpRequest = new MockHttpServletRequest();
            MockHttpServletResponse httpResponse = new MockHttpServletResponse();

            assertThatThrownBy(() -> controller.login(request, httpRequest, httpResponse))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("não encontrado");
        }

        @Test
        @DisplayName("usa X-Forwarded-For como IP do cliente quando presente")
        void usaXForwardedForComoIp() {
            LoginRequest request = new LoginRequest("user@test.com", "Senha@123");
            when(authService.login(any(), anyString()))
                .thenReturn(AuthResponse.mfaRequired(UUID.randomUUID()));

            MockHttpServletRequest httpRequest = new MockHttpServletRequest();
            httpRequest.addHeader("X-Forwarded-For", "203.0.113.9, 10.0.0.5");
            MockHttpServletResponse httpResponse = new MockHttpServletResponse();

            controller.login(request, httpRequest, httpResponse);

            verify(authService).login(request, "203.0.113.9");
        }

        @Test
        @DisplayName("usa X-Real-IP quando X-Forwarded-For está ausente")
        void usaXRealIpQuandoSemForwardedFor() {
            LoginRequest request = new LoginRequest("user@test.com", "Senha@123");
            when(authService.login(any(), anyString()))
                .thenReturn(AuthResponse.mfaRequired(UUID.randomUUID()));

            MockHttpServletRequest httpRequest = new MockHttpServletRequest();
            httpRequest.addHeader("X-Real-IP", "198.51.100.3");
            MockHttpServletResponse httpResponse = new MockHttpServletResponse();

            controller.login(request, httpRequest, httpResponse);

            verify(authService).login(request, "198.51.100.3");
        }

        @Test
        @DisplayName("usa o remoteAddr quando não há headers de proxy")
        void usaRemoteAddrQuandoSemHeaders() {
            LoginRequest request = new LoginRequest("user@test.com", "Senha@123");
            when(authService.login(any(), anyString()))
                .thenReturn(AuthResponse.mfaRequired(UUID.randomUUID()));

            MockHttpServletRequest httpRequest = new MockHttpServletRequest();
            httpRequest.setRemoteAddr("192.168.1.50");
            MockHttpServletResponse httpResponse = new MockHttpServletResponse();

            controller.login(request, httpRequest, httpResponse);

            verify(authService).login(request, "192.168.1.50");
        }
    }

    @Nested
    @DisplayName("refresh")
    class Refresh {

        @Test
        @DisplayName("renova o token quando o cookie de refresh está presente")
        void renovaTokenComCookiePresente() {
            TokenService.TokenPair tokens = new TokenService.TokenPair("a", "r", Instant.now());
            when(tokenService.rotateRefreshToken("refresh-abc", "127.0.0.1")).thenReturn(tokens);

            MockHttpServletRequest httpRequest = new MockHttpServletRequest();
            httpRequest.setRemoteAddr("127.0.0.1");
            httpRequest.setCookies(new Cookie("refresh_token", "refresh-abc"));
            MockHttpServletResponse httpResponse = new MockHttpServletResponse();

            ResponseEntity<ApiResponse<MessageResponse>> response = controller.refresh(httpRequest, httpResponse);

            assertThat(response.getBody().getData().message()).contains("renovado");
            verify(authCookieService).setAuthCookies(httpResponse, tokens);
        }

        @Test
        @DisplayName("lança 401 quando não há cookie de refresh token")
        void lancaExcecaoSemCookieDeRefresh() {
            MockHttpServletRequest httpRequest = new MockHttpServletRequest();
            MockHttpServletResponse httpResponse = new MockHttpServletResponse();

            assertThatThrownBy(() -> controller.refresh(httpRequest, httpResponse))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ausente");
        }
    }

    @Nested
    @DisplayName("logout")
    class Logout {

        @Test
        @DisplayName("revoga o refresh token e limpa os cookies")
        void revogaTokenELimpaCookies() {
            MockHttpServletRequest httpRequest = new MockHttpServletRequest();
            httpRequest.setRemoteAddr("127.0.0.1");
            httpRequest.setCookies(new Cookie("refresh_token", "refresh-xyz"));
            MockHttpServletResponse httpResponse = new MockHttpServletResponse();

            ResponseEntity<ApiResponse<MessageResponse>> response = controller.logout(httpRequest, httpResponse);

            verify(tokenService).revokeRefreshToken("refresh-xyz", "127.0.0.1");
            verify(authCookieService).clearAuthCookies(httpResponse);
            assertThat(response.getBody().getData().message()).contains("encerrada");
        }

        @Test
        @DisplayName("funciona mesmo sem cookie de refresh token presente")
        void funcionaSemCookiePresente() {
            MockHttpServletRequest httpRequest = new MockHttpServletRequest();
            MockHttpServletResponse httpResponse = new MockHttpServletResponse();

            controller.logout(httpRequest, httpResponse);

            verify(tokenService).revokeRefreshToken(null, "127.0.0.1");
        }
    }

    @Nested
    @DisplayName("verifyEmail")
    class VerifyEmail {

        @Test
        @DisplayName("delega ao serviço e retorna a mensagem")
        void delegaAoServico() {
            when(authService.verifyEmail("tok-123")).thenReturn(new MessageResponse("E-mail verificado"));

            ResponseEntity<ApiResponse<MessageResponse>> response = controller.verifyEmail("tok-123");

            assertThat(response.getBody().getData().message()).isEqualTo("E-mail verificado");
        }
    }

    @Nested
    @DisplayName("forgotPassword")
    class ForgotPassword {

        @Test
        @DisplayName("delega ao serviço com o IP do cliente")
        void delegaAoServicoComIp() {
            ForgotPasswordRequest request = new ForgotPasswordRequest("user@test.com");
            when(authService.forgotPassword(any(), anyString()))
                .thenReturn(new MessageResponse("Se o e-mail existir, enviaremos instruções"));
            MockHttpServletRequest httpRequest = new MockHttpServletRequest();
            httpRequest.setRemoteAddr("127.0.0.1");

            ResponseEntity<ApiResponse<MessageResponse>> response =
                controller.forgotPassword(request, httpRequest);

            assertThat(response.getBody().getData().message()).contains("instruções");
        }
    }

    @Nested
    @DisplayName("resetPassword")
    class ResetPassword {

        @Test
        @DisplayName("delega ao serviço com o IP do cliente")
        void delegaAoServicoComIp() {
            ResetPasswordRequest request = new ResetPasswordRequest("tok-abc", "NovaSenha@123");
            when(authService.resetPassword(any(), anyString()))
                .thenReturn(new MessageResponse("Senha redefinida com sucesso"));
            MockHttpServletRequest httpRequest = new MockHttpServletRequest();
            httpRequest.setRemoteAddr("127.0.0.1");

            ResponseEntity<ApiResponse<MessageResponse>> response =
                controller.resetPassword(request, httpRequest);

            assertThat(response.getBody().getData().message()).contains("redefinida");
        }
    }

    @Nested
    @DisplayName("me")
    class Me {

        @Test
        @DisplayName("retorna os dados do usuário autenticado")
        void retornaDadosDoUsuario() {
            UUID userId = UUID.randomUUID();
            AuthResponse authResponse = AuthResponse.of(userId, "Ana", "Silva", "ana@test.com", "MEMBER", true);
            when(authService.getUserInfo(userId.toString())).thenReturn(authResponse);

            ResponseEntity<ApiResponse<AuthResponse>> response = controller.me(userId.toString());

            assertThat(response.getBody().getData().email()).isEqualTo("ana@test.com");
        }
    }
}
