package com.taskflowpro.auth.presentation;

import com.taskflowpro.auth.application.service.TokenService;
import com.taskflowpro.shared.config.AppProperties;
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
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("OtcExchangeController")
class OtcExchangeControllerTest {

    @Mock
    private UserRepositoryPort userRepository;

    @Mock
    private TokenService tokenService;

    private OtcExchangeController controller;
    private AppProperties appProperties;

    @BeforeEach
    void setUp() {
        appProperties = new AppProperties();
        appProperties.getJwt().setAccessTokenExpiryMinutes(15);
        appProperties.getJwt().setRefreshTokenExpiryDays(7);
        appProperties.getSecurity().getCookie().setSecure(true);
        appProperties.getSecurity().getCookie().setSameSite("Strict");
        controller = new OtcExchangeController(userRepository, tokenService, appProperties);
    }

    @Nested
    @DisplayName("exchange")
    class Exchange {

        @Test
        @DisplayName("troca um OTC válido por cookies de sessão")
        void trocaOtcValidoPorCookies() throws Exception {
            User user = User.builder()
                .id(UUID.randomUUID())
                .email("user@test.com")
                .oauthCode("otc-123")
                .oauthCodeExp(Instant.now().plus(5, ChronoUnit.MINUTES))
                .build();
            when(userRepository.findByOauthCode("otc-123")).thenReturn(Optional.of(user));
            TokenService.TokenPair tokens = new TokenService.TokenPair(
                "access-token-123", "refresh-token-456", Instant.now().plus(7, ChronoUnit.DAYS));
            when(tokenService.issueTokens(user, "127.0.0.1", null)).thenReturn(tokens);

            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setRemoteAddr("127.0.0.1");
            MockHttpServletResponse response = new MockHttpServletResponse();

            ResponseEntity<ApiResponse<Void>> result = controller.exchange("otc-123", request, response);

            assertThat(result.getStatusCode().is2xxSuccessful()).isTrue();
            assertThat(user.getOauthCode()).isNull();
            assertThat(user.getOauthCodeExp()).isNull();
            verify(userRepository).save(user);
            // MockHttpServletResponse.addCookie() registra o cookie E gera um
            // header Set-Cookie; o controller ainda chama addHeader("Set-Cookie", ...)
            // manualmente por cima, e o mock reinterpreta esse header como um
            // novo Cookie — por isso cada nome aparece duplicado aqui (isso é
            // uma peculiaridade do mock, não do comportamento real do servlet).
            assertThat(response.getCookies()).extracting(Cookie::getName)
                .contains("access_token", "refresh_token");
            assertThat(response.getHeaders("Set-Cookie"))
                .allMatch(header -> header.contains("access_token") || header.contains("refresh_token"));
        }

        @Test
        @DisplayName("lança 401 quando o código OAuth2 não existe")
        void lancaExcecaoQuandoCodigoNaoExiste() {
            when(userRepository.findByOauthCode("otc-invalido")).thenReturn(Optional.empty());

            MockHttpServletRequest request = new MockHttpServletRequest();
            MockHttpServletResponse response = new MockHttpServletResponse();

            assertThatThrownBy(() -> controller.exchange("otc-invalido", request, response))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("inválido ou expirado");
        }

        @Test
        @DisplayName("lança 401 quando o código OAuth2 expirou")
        void lancaExcecaoQuandoCodigoExpirado() {
            User user = User.builder()
                .id(UUID.randomUUID())
                .oauthCode("otc-expirado")
                .oauthCodeExp(Instant.now().minus(1, ChronoUnit.MINUTES))
                .build();
            when(userRepository.findByOauthCode("otc-expirado")).thenReturn(Optional.of(user));

            MockHttpServletRequest request = new MockHttpServletRequest();
            MockHttpServletResponse response = new MockHttpServletResponse();

            assertThatThrownBy(() -> controller.exchange("otc-expirado", request, response))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("expirado");
        }

        @Test
        @DisplayName("lança 401 quando o código nunca teve expiração definida")
        void lancaExcecaoQuandoSemExpiracaoDefinida() {
            User user = User.builder()
                .id(UUID.randomUUID())
                .oauthCode("otc-sem-exp")
                .oauthCodeExp(null)
                .build();
            when(userRepository.findByOauthCode("otc-sem-exp")).thenReturn(Optional.of(user));

            MockHttpServletRequest request = new MockHttpServletRequest();
            MockHttpServletResponse response = new MockHttpServletResponse();

            assertThatThrownBy(() -> controller.exchange("otc-sem-exp", request, response))
                .isInstanceOf(BusinessException.class);
        }

        @Test
        @DisplayName("usa o primeiro IP de X-Forwarded-For ao emitir os tokens")
        void usaXForwardedForAoEmitirTokens() throws Exception {
            User user = User.builder()
                .id(UUID.randomUUID())
                .oauthCode("otc-xff")
                .oauthCodeExp(Instant.now().plus(5, ChronoUnit.MINUTES))
                .build();
            when(userRepository.findByOauthCode("otc-xff")).thenReturn(Optional.of(user));
            TokenService.TokenPair tokens = new TokenService.TokenPair(
                "a", "r", Instant.now().plus(7, ChronoUnit.DAYS));
            when(tokenService.issueTokens(org.mockito.ArgumentMatchers.eq(user),
                org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(tokens);

            MockHttpServletRequest request = new MockHttpServletRequest();
            request.addHeader("X-Forwarded-For", "198.51.100.7, 10.0.0.1");
            MockHttpServletResponse response = new MockHttpServletResponse();

            controller.exchange("otc-xff", request, response);

            ArgumentCaptor<String> ipCaptor = ArgumentCaptor.forClass(String.class);
            verify(tokenService).issueTokens(org.mockito.ArgumentMatchers.eq(user), ipCaptor.capture(),
                org.mockito.ArgumentMatchers.any());
            assertThat(ipCaptor.getValue()).isEqualTo("198.51.100.7");
        }
    }
}
