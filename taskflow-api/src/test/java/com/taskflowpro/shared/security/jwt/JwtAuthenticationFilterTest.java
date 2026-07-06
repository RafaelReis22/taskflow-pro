package com.taskflowpro.shared.security.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("JwtAuthenticationFilter")
class JwtAuthenticationFilterTest {

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    private JwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        filter = new JwtAuthenticationFilter(jwtTokenProvider);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Nested
    @DisplayName("doFilterInternal")
    class DoFilterInternal {

        @Test
        @DisplayName("autentica via cookie access_token quando o token é válido")
        void autenticaViaCookie() throws Exception {
            String userId = UUID.randomUUID().toString();
            String orgId = UUID.randomUUID().toString();
            Claims claims = mockClaims(userId, "ADMIN", orgId);
            when(jwtTokenProvider.validateToken("token-valido")).thenReturn(claims);

            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setCookies(new Cookie("access_token", "token-valido"));
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilterInternal(request, response, chain);

            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            assertThat(auth).isNotNull();
            assertThat(auth.getPrincipal()).isEqualTo(userId);
            assertThat(auth.getDetails()).isEqualTo(orgId);
            assertThat(auth.getAuthorities())
                .extracting(Object::toString)
                .containsExactly("ROLE_ADMIN");
            assertThat(chain.getRequest()).isNotNull();
        }

        @Test
        @DisplayName("autentica via header Authorization quando não há cookie")
        void autenticaViaHeader() throws Exception {
            String userId = UUID.randomUUID().toString();
            Claims claims = mockClaims(userId, "MEMBER", null);
            when(jwtTokenProvider.validateToken("token-do-header")).thenReturn(claims);

            MockHttpServletRequest request = new MockHttpServletRequest();
            request.addHeader("Authorization", "Bearer token-do-header");
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilterInternal(request, response, chain);

            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            assertThat(auth).isNotNull();
            assertThat(auth.getPrincipal()).isEqualTo(userId);
        }

        @Test
        @DisplayName("prioriza cookie sobre header quando ambos estão presentes")
        void priorizaCookieSobreHeader() throws Exception {
            String userIdCookie = UUID.randomUUID().toString();
            Claims claims = mockClaims(userIdCookie, "MEMBER", null);
            when(jwtTokenProvider.validateToken("token-cookie")).thenReturn(claims);

            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setCookies(new Cookie("access_token", "token-cookie"));
            request.addHeader("Authorization", "Bearer token-header-diferente");
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilterInternal(request, response, chain);

            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            assertThat(auth.getPrincipal()).isEqualTo(userIdCookie);
        }

        @Test
        @DisplayName("não autentica e segue a cadeia quando não há cookie nem header")
        void naoAutenticaSemToken() throws Exception {
            MockHttpServletRequest request = new MockHttpServletRequest();
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilterInternal(request, response, chain);

            assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
            assertThat(chain.getRequest()).isNotNull();
        }

        @Test
        @DisplayName("não autentica quando o token é inválido, mas segue a cadeia")
        void naoAutenticaComTokenInvalido() throws Exception {
            when(jwtTokenProvider.validateToken(anyString()))
                .thenThrow(new JwtException("token inválido"));

            MockHttpServletRequest request = new MockHttpServletRequest();
            request.addHeader("Authorization", "Bearer token-invalido");
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilterInternal(request, response, chain);

            assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
            assertThat(chain.getRequest()).isNotNull();
        }

        @Test
        @DisplayName("ignora cookie com nome diferente e cai para o header")
        void ignoraCookieComNomeDiferente() throws Exception {
            String userId = UUID.randomUUID().toString();
            Claims claims = mockClaims(userId, "MEMBER", null);
            when(jwtTokenProvider.validateToken("token-do-header")).thenReturn(claims);

            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setCookies(new Cookie("outro_cookie", "valor-qualquer"));
            request.addHeader("Authorization", "Bearer token-do-header");
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilterInternal(request, response, chain);

            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            assertThat(auth).isNotNull();
            assertThat(auth.getPrincipal()).isEqualTo(userId);
        }

        @Test
        @DisplayName("limpa o MDC de userId e orgId após a requisição")
        void limpaMdcAposRequisicao() throws Exception {
            String userId = UUID.randomUUID().toString();
            Claims claims = mockClaims(userId, "MEMBER", "org-1");
            when(jwtTokenProvider.validateToken("token-valido")).thenReturn(claims);

            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setCookies(new Cookie("access_token", "token-valido"));
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilterInternal(request, response, chain);

            assertThat(org.slf4j.MDC.get("userId")).isNull();
            assertThat(org.slf4j.MDC.get("orgId")).isNull();
        }
    }

    private Claims mockClaims(String subject, String role, String orgId) {
        Claims claims = org.mockito.Mockito.mock(Claims.class);
        when(claims.getSubject()).thenReturn(subject);
        when(claims.get("role", String.class)).thenReturn(role);
        when(claims.get("orgId", String.class)).thenReturn(orgId);
        return claims;
    }
}
