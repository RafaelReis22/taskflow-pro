package com.taskflowpro.shared.security.billing;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflowpro.billing.application.port.out.SubscriptionRepository;
import com.taskflowpro.billing.domain.entity.Subscription;
import com.taskflowpro.billing.domain.enums.PlanTier;
import com.taskflowpro.billing.domain.enums.SubscriptionStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("SubscriptionGateFilter")
class SubscriptionGateFilterTest {

    @Mock
    private SubscriptionRepository subscriptionRepository;

    private SubscriptionGateFilter filter;

    @BeforeEach
    void setUp() {
        filter = new SubscriptionGateFilter(subscriptionRepository, new ObjectMapper());
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void autenticarComo(UUID orgId) {
        var authentication = new UsernamePasswordAuthenticationToken("user", null, List.of());
        authentication.setDetails(orgId != null ? orgId.toString() : null);
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    @Nested
    @DisplayName("shouldNotFilter")
    class ShouldNotFilterTests {

        @Test
        @DisplayName("ignora rotas de autenticação")
        void ignoraRotasDeAutenticacao() {
            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setRequestURI("/api/v1/auth/login");

            assertThat(filter.shouldNotFilter(request)).isTrue();
        }

        @Test
        @DisplayName("ignora rotas de billing")
        void ignoraRotasDeBilling() {
            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setRequestURI("/api/v1/billing/checkout");

            assertThat(filter.shouldNotFilter(request)).isTrue();
        }

        @Test
        @DisplayName("ignora rotas de actuator")
        void ignoraRotasDeActuator() {
            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setRequestURI("/actuator/health");

            assertThat(filter.shouldNotFilter(request)).isTrue();
        }

        @Test
        @DisplayName("não ignora rotas normais de negócio")
        void naoIgnoraRotasNormais() {
            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setRequestURI("/api/v1/tasks");

            assertThat(filter.shouldNotFilter(request)).isFalse();
        }
    }

    @Nested
    @DisplayName("doFilterInternal")
    class DoFilterInternalTests {

        @Test
        @DisplayName("segue a cadeia quando não há autenticação")
        void segueACadeiaSemAutenticacao() throws Exception {
            MockHttpServletRequest request = new MockHttpServletRequest();
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilterInternal(request, response, chain);

            assertThat(chain.getRequest()).isNotNull();
            assertThat(response.getStatus()).isEqualTo(HttpStatus.OK.value());
        }

        @Test
        @DisplayName("segue a cadeia quando orgId está ausente nos detalhes")
        void segueACadeiaSemOrgId() throws Exception {
            autenticarComo(null);
            MockHttpServletRequest request = new MockHttpServletRequest();
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilterInternal(request, response, chain);

            assertThat(chain.getRequest()).isNotNull();
        }

        @Test
        @DisplayName("segue a cadeia quando não existe assinatura para a organização")
        void segueACadeiaSemAssinatura() throws Exception {
            UUID orgId = UUID.randomUUID();
            autenticarComo(orgId);
            when(subscriptionRepository.findByOrganizationId(orgId)).thenReturn(Optional.empty());

            MockHttpServletRequest request = new MockHttpServletRequest();
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilterInternal(request, response, chain);

            assertThat(chain.getRequest()).isNotNull();
        }

        @Test
        @DisplayName("bloqueia com 402 quando a assinatura está PAST_DUE")
        void bloqueiaQuandoPastDue() throws Exception {
            UUID orgId = UUID.randomUUID();
            autenticarComo(orgId);
            Subscription sub = Subscription.builder()
                .organizationId(orgId).plan(PlanTier.PRO).status(SubscriptionStatus.PAST_DUE).build();
            when(subscriptionRepository.findByOrganizationId(orgId)).thenReturn(Optional.of(sub));

            MockHttpServletRequest request = new MockHttpServletRequest();
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilterInternal(request, response, chain);

            assertThat(response.getStatus()).isEqualTo(HttpStatus.PAYMENT_REQUIRED.value());
            assertThat(chain.getRequest()).isNull();
            assertThat(response.getContentAsString()).contains("pagamento");
        }

        @Test
        @DisplayName("bloqueia com 402 quando a assinatura está CANCELED")
        void bloqueiaQuandoCanceled() throws Exception {
            UUID orgId = UUID.randomUUID();
            autenticarComo(orgId);
            Subscription sub = Subscription.builder()
                .organizationId(orgId).plan(PlanTier.PRO).status(SubscriptionStatus.CANCELED).build();
            when(subscriptionRepository.findByOrganizationId(orgId)).thenReturn(Optional.of(sub));

            MockHttpServletRequest request = new MockHttpServletRequest();
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilterInternal(request, response, chain);

            assertThat(response.getStatus()).isEqualTo(HttpStatus.PAYMENT_REQUIRED.value());
            assertThat(response.getContentAsString()).contains("cancelada");
        }

        @Test
        @DisplayName("bloqueia com 402 quando o trial expirou")
        void bloqueiaQuandoTrialExpirado() throws Exception {
            UUID orgId = UUID.randomUUID();
            autenticarComo(orgId);
            Subscription sub = Subscription.builder()
                .organizationId(orgId).plan(PlanTier.PRO).status(SubscriptionStatus.TRIALING)
                .trialEndsAt(Instant.now().minus(1, ChronoUnit.DAYS)).build();
            when(subscriptionRepository.findByOrganizationId(orgId)).thenReturn(Optional.of(sub));

            MockHttpServletRequest request = new MockHttpServletRequest();
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilterInternal(request, response, chain);

            assertThat(response.getStatus()).isEqualTo(HttpStatus.PAYMENT_REQUIRED.value());
            assertThat(response.getContentAsString()).contains("trial expirou");
        }

        @Test
        @DisplayName("segue a cadeia quando o trial ainda não expirou")
        void segueACadeiaQuandoTrialAindaValido() throws Exception {
            UUID orgId = UUID.randomUUID();
            autenticarComo(orgId);
            Subscription sub = Subscription.builder()
                .organizationId(orgId).plan(PlanTier.PRO).status(SubscriptionStatus.TRIALING)
                .trialEndsAt(Instant.now().plus(1, ChronoUnit.DAYS)).build();
            when(subscriptionRepository.findByOrganizationId(orgId)).thenReturn(Optional.of(sub));

            MockHttpServletRequest request = new MockHttpServletRequest();
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilterInternal(request, response, chain);

            assertThat(chain.getRequest()).isNotNull();
            assertThat(response.getStatus()).isEqualTo(HttpStatus.OK.value());
        }

        @Test
        @DisplayName("segue a cadeia quando a assinatura está ACTIVE")
        void segueACadeiaQuandoAtiva() throws Exception {
            UUID orgId = UUID.randomUUID();
            autenticarComo(orgId);
            Subscription sub = Subscription.builder()
                .organizationId(orgId).plan(PlanTier.PRO).status(SubscriptionStatus.ACTIVE).build();
            when(subscriptionRepository.findByOrganizationId(orgId)).thenReturn(Optional.of(sub));

            MockHttpServletRequest request = new MockHttpServletRequest();
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilterInternal(request, response, chain);

            assertThat(chain.getRequest()).isNotNull();
        }

        @Test
        @DisplayName("segue a cadeia quando orgId nos detalhes não é um UUID válido")
        void segueACadeiaComOrgIdInvalido() throws Exception {
            var authentication = new UsernamePasswordAuthenticationToken("user", null, List.of());
            authentication.setDetails("nao-e-um-uuid");
            SecurityContextHolder.getContext().setAuthentication(authentication);

            MockHttpServletRequest request = new MockHttpServletRequest();
            MockHttpServletResponse response = new MockHttpServletResponse();
            MockFilterChain chain = new MockFilterChain();

            filter.doFilterInternal(request, response, chain);

            assertThat(chain.getRequest()).isNotNull();
            assertThat(response.getStatus()).isEqualTo(HttpStatus.OK.value());
        }
    }
}
