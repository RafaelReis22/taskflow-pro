package com.taskflowpro.shared.security.ratelimit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflowpro.shared.config.AppProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("RateLimitFilter")
class RateLimitFilterTest {

    private static final String LOGIN_URI = "/api/v1/auth/login";
    private static final String API_URI = "/api/v1/tasks";

    private AppProperties appProperties;
    private RateLimitFilter filter;

    @BeforeEach
    void setUp() {
        appProperties = new AppProperties();
        AppProperties.Security.RateLimit rateLimit = appProperties.getSecurity().getRateLimit();
        rateLimit.setLogin(new AppProperties.Security.RateLimit.Bucket(2, 2, 15));
        rateLimit.setApi(new AppProperties.Security.RateLimit.Bucket(3, 3, 1));

        filter = new RateLimitFilter(appProperties, new ObjectMapper());
    }

    private MockHttpServletRequest requestPara(String uri) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI(uri);
        request.setRemoteAddr("10.0.0.1");
        return request;
    }

    @Nested
    @DisplayName("doFilterInternal")
    class DoFilterInternal {

        @Test
        @DisplayName("permite requisições dentro da capacidade configurada")
        void permiteRequisicoesDentroDaCapacidade() throws Exception {
            for (int i = 0; i < 3; i++) {
                MockHttpServletRequest request = requestPara(API_URI);
                MockHttpServletResponse response = new MockHttpServletResponse();
                MockFilterChain chain = new MockFilterChain();

                filter.doFilterInternal(request, response, chain);

                assertThat(chain.getRequest()).as("chamada %d deve passar", i + 1).isNotNull();
                assertThat(response.getStatus()).isEqualTo(HttpStatus.OK.value());
            }
        }

        @Test
        @DisplayName("bloqueia com 429 quando excede a capacidade do bucket da API")
        void bloqueiaAposExcederCapacidadeApi() throws Exception {
            for (int i = 0; i < 3; i++) {
                filter.doFilterInternal(requestPara(API_URI), new MockHttpServletResponse(), new MockFilterChain());
            }

            MockHttpServletRequest request = requestPara(API_URI);
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilterInternal(request, response, chain);

            assertThat(response.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS.value());
            assertThat(chain.getRequest()).isNull();
            assertThat(response.getContentAsString()).contains("Muitas tentativas");
            assertThat(response.getContentType()).contains("application/json");
        }

        @Test
        @DisplayName("usa bucket de login separado, com capacidade própria, para /auth/login")
        void usaBucketDeLoginSeparado() throws Exception {
            for (int i = 0; i < 2; i++) {
                filter.doFilterInternal(requestPara(LOGIN_URI), new MockHttpServletResponse(), new MockFilterChain());
            }

            MockHttpServletRequest request = requestPara(LOGIN_URI);
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilterInternal(request, response, chain);

            assertThat(response.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS.value());
        }

        @Test
        @DisplayName("bucket de login exaurido não afeta o bucket de API do mesmo cliente")
        void bucketsDeLoginEApiSaoIndependentes() throws Exception {
            for (int i = 0; i < 2; i++) {
                filter.doFilterInternal(requestPara(LOGIN_URI), new MockHttpServletResponse(), new MockFilterChain());
            }
            filter.doFilterInternal(requestPara(LOGIN_URI), new MockHttpServletResponse(), new MockFilterChain());

            MockHttpServletRequest request = requestPara(API_URI);
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilterInternal(request, response, chain);

            assertThat(response.getStatus()).isEqualTo(HttpStatus.OK.value());
            assertThat(chain.getRequest()).isNotNull();
        }

        @Test
        @DisplayName("clientes diferentes possuem buckets independentes")
        void clientesDiferentesTemBucketsIndependentes() throws Exception {
            for (int i = 0; i < 3; i++) {
                MockHttpServletRequest request = requestPara(API_URI);
                request.setRemoteAddr("10.0.0.1");
                filter.doFilterInternal(request, new MockHttpServletResponse(), new MockFilterChain());
            }

            MockHttpServletRequest outroCliente = requestPara(API_URI);
            outroCliente.setRemoteAddr("10.0.0.2");
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilterInternal(outroCliente, response, chain);

            assertThat(response.getStatus()).isEqualTo(HttpStatus.OK.value());
            assertThat(chain.getRequest()).isNotNull();
        }

        @Test
        @DisplayName("usa o primeiro IP de X-Forwarded-For para identificar o cliente")
        void usaXForwardedForParaIdentificarCliente() throws Exception {
            for (int i = 0; i < 3; i++) {
                MockHttpServletRequest request = requestPara(API_URI);
                request.addHeader("X-Forwarded-For", "203.0.113.5, 10.0.0.9");
                filter.doFilterInternal(request, new MockHttpServletResponse(), new MockFilterChain());
            }

            MockHttpServletRequest request = requestPara(API_URI);
            request.addHeader("X-Forwarded-For", "203.0.113.5, 10.0.0.9");
            MockHttpServletResponse response = new MockHttpServletResponse();

            filter.doFilterInternal(request, response, new MockFilterChain());

            assertThat(response.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS.value());
        }
    }
}
