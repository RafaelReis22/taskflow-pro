package com.taskflowpro.auth.infrastructure.oauth2;

import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("OAuth2AuthenticationSuccessHandler")
class OAuth2AuthenticationSuccessHandlerTest {

    @Mock
    private UserRepositoryPort userRepository;

    @Mock
    private Authentication authentication;

    @Mock
    private OAuth2User oauthUser;

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    private OAuth2AuthenticationSuccessHandler handler;

    @BeforeEach
    void setUp() {
        handler = new OAuth2AuthenticationSuccessHandler(userRepository);
        ReflectionTestUtils.setField(handler, "frontendUrl", "https://app.taskflowpro.com");
        lenient().when(authentication.getPrincipal()).thenReturn(oauthUser);
    }

    @Nested
    @DisplayName("onAuthenticationSuccess")
    class OnAuthenticationSuccess {

        @Test
        @DisplayName("redireciona com erro quando o e-mail não está disponível no OAuth2")
        void deveRedirecionarComErroQuandoEmailAusente() throws Exception {
            when(oauthUser.getAttribute("email")).thenReturn(null);

            handler.onAuthenticationSuccess(request, response, authentication);

            verify(response).sendRedirect("https://app.taskflowpro.com/auth/login?error=oauth_no_email");
            verify(userRepository, never()).findByEmailNormalized(any());
        }

        @Test
        @DisplayName("redireciona com erro quando usuário não é encontrado")
        void deveRedirecionarComErroQuandoUsuarioNaoEncontrado() throws Exception {
            when(oauthUser.getAttribute("email")).thenReturn("Dest@Test.com");
            when(userRepository.findByEmailNormalized("dest@test.com")).thenReturn(Optional.empty());

            handler.onAuthenticationSuccess(request, response, authentication);

            verify(response).sendRedirect("https://app.taskflowpro.com/auth/login?error=oauth_user_not_found");
            verify(userRepository, never()).save(any());
        }

        @Test
        @DisplayName("gera código de uso único, salva usuário e redireciona para callback")
        void deveGerarCodigoESalvarUsuarioNoSucesso() throws Exception {
            UUID userId = UUID.randomUUID();
            User user = User.builder().id(userId).email("dest@test.com").build();

            when(oauthUser.getAttribute("email")).thenReturn("dest@test.com");
            when(userRepository.findByEmailNormalized("dest@test.com")).thenReturn(Optional.of(user));
            when(userRepository.save(any())).thenReturn(user);
            when(request.getSession(false)).thenReturn(null);

            handler.onAuthenticationSuccess(request, response, authentication);

            assertThat(user.getOauthCode()).isNotBlank();
            assertThat(user.getOauthCodeExp()).isNotNull();
            verify(userRepository).save(user);
            verify(response).sendRedirect(contains(
                "https://app.taskflowpro.com/auth/oauth2/callback?code=" + user.getOauthCode()));
        }
    }
}
