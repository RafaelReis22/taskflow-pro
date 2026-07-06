package com.taskflowpro.auth.infrastructure.oauth2;

import com.taskflowpro.auth.application.port.out.EmailServicePort;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import com.taskflowpro.user.domain.enums.UserStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.RequestEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.client.RestOperations;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("CustomOAuth2UserService")
class CustomOAuth2UserServiceTest {

    @Mock
    private UserRepositoryPort userRepository;

    @Mock
    private EmailServicePort emailService;

    @Mock
    private RestOperations restOperations;

    private CustomOAuth2UserService service;

    @BeforeEach
    void setUp() {
        service = new CustomOAuth2UserService(userRepository, emailService);
        service.setRestOperations(restOperations);
    }

    private OAuth2UserRequest requestWithAttributes(Map<String, Object> attributes) {
        Map<String, Object> body = new HashMap<>(attributes);
        when(restOperations.exchange(any(RequestEntity.class), any(ParameterizedTypeReference.class)))
            .thenReturn(ResponseEntity.ok(body));

        ClientRegistration clientRegistration = ClientRegistration.withRegistrationId("google")
            .clientId("client-id")
            .clientSecret("client-secret")
            .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
            .redirectUri("https://app.taskflowpro.com/login/oauth2/code/google")
            .scope("email", "profile")
            .authorizationUri("https://accounts.google.com/o/oauth2/v2/auth")
            .tokenUri("https://oauth2.googleapis.com/token")
            .userInfoUri("https://openidconnect.googleapis.com/v1/userinfo")
            .userNameAttributeName("id")
            .clientName("Google")
            .build();

        OAuth2AccessToken accessToken = new OAuth2AccessToken(
            OAuth2AccessToken.TokenType.BEARER, "token-value",
            Instant.now(), Instant.now().plusSeconds(3600));

        return new OAuth2UserRequest(clientRegistration, accessToken);
    }

    @Nested
    @DisplayName("loadUser")
    class LoadUser {

        @Test
        @DisplayName("cria novo usuário e envia e-mail de boas-vindas quando não existe cadastro")
        void deveCriarNovoUsuarioQuandoNaoExiste() {
            OAuth2UserRequest request = requestWithAttributes(Map.of(
                "id", "12345", "email", "Dest@Test.com", "name", "Ana Silva", "picture", "http://pic/ana.png"));
            when(userRepository.findByEmailNormalized("dest@test.com")).thenReturn(Optional.empty());

            OAuth2User result = service.loadUser(request);

            assertThat(result.getAttribute("email").toString()).isEqualTo("Dest@Test.com");
            verify(emailService).sendWelcome("Dest@Test.com", "Ana");
            verify(userRepository).save(org.mockito.ArgumentMatchers.argThat(u ->
                u.getEmailNormalized().equals("dest@test.com")
                    && u.getFirstName().equals("Ana")
                    && u.getLastName().equals("Silva")
                    && u.getProvider().equals("google")
                    && u.getProviderId().equals("12345")
                    && u.getStatus() == UserStatus.ACTIVE));
        }

        @Test
        @DisplayName("usa nome padrão quando o atributo 'name' não está presente")
        void deveUsarNomePadraoQuandoNomeAusente() {
            Map<String, Object> attrs = new HashMap<>();
            attrs.put("id", "999");
            attrs.put("email", "semnome@test.com");
            OAuth2UserRequest request = requestWithAttributes(attrs);
            when(userRepository.findByEmailNormalized("semnome@test.com")).thenReturn(Optional.empty());

            service.loadUser(request);

            verify(userRepository).save(org.mockito.ArgumentMatchers.argThat(u ->
                u.getFirstName().equals("Usuário") && u.getLastName().equals("")));
        }

        @Test
        @DisplayName("vincula provider a usuário existente sem providerId e não envia boas-vindas")
        void deveVincularProviderAUsuarioExistente() {
            UUID userId = UUID.randomUUID();
            User existente = User.builder().id(userId).email("dest@test.com")
                .emailNormalized("dest@test.com").firstName("Dest").lastName("Existente")
                .status(UserStatus.PENDING_VERIFICATION).build();
            OAuth2UserRequest request = requestWithAttributes(Map.of(
                "id", "abc123", "email", "dest@test.com", "name", "Novo Nome", "picture", "http://pic/x.png"));
            when(userRepository.findByEmailNormalized("dest@test.com")).thenReturn(Optional.of(existente));

            service.loadUser(request);

            assertThat(existente.getProvider()).isEqualTo("google");
            assertThat(existente.getProviderId()).isEqualTo("abc123");
            assertThat(existente.getAvatarUrl()).isEqualTo("http://pic/x.png");
            assertThat(existente.getStatus()).isEqualTo(UserStatus.ACTIVE);
            verify(userRepository).save(existente);
            verify(emailService, never()).sendWelcome(any(), any());
        }

        @Test
        @DisplayName("não altera nem salva usuário já vinculado a um provider")
        void naoDeveAlterarUsuarioJaVinculado() {
            User existente = User.builder().id(UUID.randomUUID()).email("dest@test.com")
                .emailNormalized("dest@test.com").firstName("Dest").lastName("Ligado")
                .provider("google").providerId("already-linked")
                .status(UserStatus.ACTIVE).build();
            OAuth2UserRequest request = requestWithAttributes(Map.of(
                "id", "abc123", "email", "dest@test.com", "name", "Novo Nome"));
            when(userRepository.findByEmailNormalized("dest@test.com")).thenReturn(Optional.of(existente));

            service.loadUser(request);

            verify(userRepository, never()).save(any());
            verify(emailService, never()).sendWelcome(any(), any());
        }

        @Test
        @DisplayName("lança exceção quando o e-mail não está disponível nos atributos OAuth2")
        void deveLancarExcecaoQuandoEmailAusente() {
            Map<String, Object> attrs = new HashMap<>();
            attrs.put("id", "555");
            OAuth2UserRequest request = requestWithAttributes(attrs);

            assertThatThrownBy(() -> service.loadUser(request))
                .isInstanceOf(OAuth2AuthenticationException.class);
            verify(userRepository, never()).findByEmailNormalized(any());
        }
    }
}
