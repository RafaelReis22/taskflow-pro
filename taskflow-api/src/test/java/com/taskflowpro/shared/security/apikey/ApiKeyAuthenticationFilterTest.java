package com.taskflowpro.shared.security.apikey;

import com.taskflowpro.apikey.application.service.ApiKeyService;
import com.taskflowpro.apikey.domain.entity.ApiKey;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ApiKeyAuthenticationFilter")
class ApiKeyAuthenticationFilterTest {

    @Mock
    private ApiKeyService apiKeyService;

    private ApiKeyAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        filter = new ApiKeyAuthenticationFilter(apiKeyService);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Nested
    @DisplayName("shouldNotFilter")
    class ShouldNotFilter {

        @Test
        @DisplayName("retorna true quando não há header Authorization")
        void retornaTrueSemHeader() {
            MockHttpServletRequest request = new MockHttpServletRequest();

            assertThat(filter.shouldNotFilter(request)).isTrue();
        }

        @Test
        @DisplayName("retorna true quando o header não começa com Bearer tfp_")
        void retornaTrueComPrefixoDiferente() {
            MockHttpServletRequest request = new MockHttpServletRequest();
            request.addHeader("Authorization", "Bearer outro-token-qualquer");

            assertThat(filter.shouldNotFilter(request)).isTrue();
        }

        @Test
        @DisplayName("retorna false quando o header começa com Bearer tfp_ e não há autenticação prévia")
        void retornaFalseComPrefixoCorretoSemAutenticacaoPrevia() {
            MockHttpServletRequest request = new MockHttpServletRequest();
            request.addHeader("Authorization", "Bearer tfp_abc123");

            assertThat(filter.shouldNotFilter(request)).isFalse();
        }

        @Test
        @DisplayName("retorna true quando já existe autenticação no contexto")
        void retornaTrueQuandoJaAutenticado() {
            SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("user", null, java.util.List.of()));
            MockHttpServletRequest request = new MockHttpServletRequest();
            request.addHeader("Authorization", "Bearer tfp_abc123");

            assertThat(filter.shouldNotFilter(request)).isTrue();
        }
    }

    @Nested
    @DisplayName("doFilterInternal")
    class DoFilterInternalTests {

        @Test
        @DisplayName("autentica e registra uso quando a chave é válida")
        void autenticaComChaveValida() throws Exception {
            UUID userId = UUID.randomUUID();
            UUID orgId = UUID.randomUUID();
            ApiKey key = ApiKey.builder().id(UUID.randomUUID()).userId(userId).organizationId(orgId).build();
            when(apiKeyService.authenticate("tfp_abc123")).thenReturn(key);

            MockHttpServletRequest request = new MockHttpServletRequest();
            request.addHeader("Authorization", "Bearer tfp_abc123");
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilterInternal(request, response, chain);

            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            assertThat(auth).isNotNull();
            assertThat(auth.getPrincipal()).isEqualTo(userId.toString());
            assertThat(auth.getDetails()).isEqualTo(orgId.toString());
            assertThat(auth.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_USER");
            verify(apiKeyService).recordUsage(key);
            assertThat(chain.getRequest()).isNotNull();
        }

        @Test
        @DisplayName("não autentica e segue a cadeia quando a chave é inválida")
        void naoAutenticaComChaveInvalida() throws Exception {
            when(apiKeyService.authenticate("tfp_invalida")).thenReturn(null);

            MockHttpServletRequest request = new MockHttpServletRequest();
            request.addHeader("Authorization", "Bearer tfp_invalida");
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilterInternal(request, response, chain);

            assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
            verify(apiKeyService, never()).recordUsage(org.mockito.ArgumentMatchers.any());
            assertThat(chain.getRequest()).isNotNull();
        }
    }
}
