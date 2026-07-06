package com.taskflowpro.billing.presentation;

import com.taskflowpro.billing.application.dto.response.CheckoutResponse;
import com.taskflowpro.billing.application.dto.response.SubscriptionResponse;
import com.taskflowpro.billing.application.service.BillingService;
import com.taskflowpro.billing.domain.enums.PlanTier;
import com.taskflowpro.billing.domain.enums.SubscriptionStatus;
import com.taskflowpro.organization.application.port.out.OrganizationRepositoryPort;
import com.taskflowpro.organization.domain.entity.Organization;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.shared.response.ApiResponse;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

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
@DisplayName("BillingController")
class BillingControllerTest {

    @Mock
    private BillingService billingService;

    @Mock
    private UserRepositoryPort userRepository;

    @Mock
    private OrganizationRepositoryPort organizationRepository;

    private BillingController controller;

    @BeforeEach
    void setUp() {
        controller = new BillingController(billingService, userRepository, organizationRepository);
    }

    @Nested
    @DisplayName("criarCheckout")
    class CriarCheckout {

        @Test
        @DisplayName("resolve o e-mail do usuário autenticado e delega para o serviço")
        void deveResolverEmailEDelegarParaOServico() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            User user = User.builder().id(userId).email("user@test.com").build();
            CheckoutResponse checkout = new CheckoutResponse("https://checkout.stripe.com/session");

            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(billingService.criarCheckout(orgId, "user@test.com", PlanTier.PRO)).thenReturn(checkout);

            ResponseEntity<ApiResponse<CheckoutResponse>> response =
                controller.criarCheckout(orgId, PlanTier.PRO, userId.toString());

            assertThat(response.getBody().getData().checkoutUrl())
                .isEqualTo("https://checkout.stripe.com/session");
        }

        @Test
        @DisplayName("lança exceção quando o usuário autenticado não é encontrado")
        void deveLancarExcecaoQuandoUsuarioNaoEncontrado() {
            UUID orgId = UUID.randomUUID();
            UUID userId = UUID.randomUUID();
            when(userRepository.findById(userId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> controller.criarCheckout(orgId, PlanTier.PRO, userId.toString()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Usuário não encontrado");
        }
    }

    @Nested
    @DisplayName("buscarAssinatura")
    class BuscarAssinatura {

        @Test
        @DisplayName("delega para o serviço de billing")
        void deveDelegarParaOServico() {
            UUID orgId = UUID.randomUUID();
            SubscriptionResponse resposta = new SubscriptionResponse(
                UUID.randomUUID(), orgId, PlanTier.FREE, "Gratuito", SubscriptionStatus.ACTIVE,
                3, 5, 100L, null, null, null);
            when(billingService.buscarAssinatura(orgId)).thenReturn(resposta);

            ResponseEntity<ApiResponse<SubscriptionResponse>> response = controller.buscarAssinatura(orgId);

            assertThat(response.getBody().getData()).isEqualTo(resposta);
        }
    }

    @Nested
    @DisplayName("atualizarDadosFiscais")
    class AtualizarDadosFiscais {

        @Test
        @DisplayName("atualiza dados fiscais quando CPF é válido")
        void deveAtualizarDadosComCpfValido() {
            UUID orgId = UUID.randomUUID();
            Organization org = Organization.builder().id(orgId).name("Org").build();
            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));

            Map<String, String> body = Map.of(
                "cpfCnpj", "12345678900", "razaoSocial", "Empresa LTDA",
                "emailCobranca", "financeiro@test.com", "endereco", "Rua X, 123");

            controller.atualizarDadosFiscais(orgId, body);

            assertThat(org.getCnpj()).isEqualTo("12345678900");
            assertThat(org.getBillingName()).isEqualTo("Empresa LTDA");
            assertThat(org.getBillingEmail()).isEqualTo("financeiro@test.com");
            verify(organizationRepository).save(org);
        }

        @Test
        @DisplayName("aceita CNPJ com 14 dígitos")
        void deveAceitarCnpjComQuatorzeDigitos() {
            UUID orgId = UUID.randomUUID();
            Organization org = Organization.builder().id(orgId).name("Org").build();
            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));

            controller.atualizarDadosFiscais(orgId, Map.of("cpfCnpj", "12345678000199"));

            assertThat(org.getCnpj()).isEqualTo("12345678000199");
        }

        @Test
        @DisplayName("rejeita CPF/CNPJ com formato inválido")
        void deveRejeitarCpfCnpjInvalido() {
            UUID orgId = UUID.randomUUID();

            assertThatThrownBy(() -> controller.atualizarDadosFiscais(orgId, Map.of("cpfCnpj", "abc123")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("CPF ou CNPJ inválido");
            verify(organizationRepository, never()).save(any());
        }

        @Test
        @DisplayName("não falha quando organização não existe")
        void naoDeveFalharQuandoOrganizacaoNaoExiste() {
            UUID orgId = UUID.randomUUID();
            when(organizationRepository.findById(orgId)).thenReturn(Optional.empty());

            ResponseEntity<ApiResponse<Void>> response =
                controller.atualizarDadosFiscais(orgId, Map.of("cpfCnpj", "12345678900"));

            assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
            verify(organizationRepository, never()).save(any());
        }

        @Test
        @DisplayName("permite requisição sem cpfCnpj informado")
        void devePermitirRequisicaoSemCpfCnpj() {
            UUID orgId = UUID.randomUUID();
            Organization org = Organization.builder().id(orgId).name("Org").build();
            when(organizationRepository.findById(orgId)).thenReturn(Optional.of(org));

            controller.atualizarDadosFiscais(orgId, Map.of("razaoSocial", "Empresa Sem CPF"));

            assertThat(org.getBillingName()).isEqualTo("Empresa Sem CPF");
            assertThat(org.getCnpj()).isNull();
        }
    }

    @Nested
    @DisplayName("cancelarAssinatura")
    class CancelarAssinatura {

        @Test
        @DisplayName("delega para o serviço de billing")
        void deveDelegarParaOServico() {
            UUID orgId = UUID.randomUUID();
            SubscriptionResponse resposta = new SubscriptionResponse(
                UUID.randomUUID(), orgId, PlanTier.FREE, "Gratuito", SubscriptionStatus.CANCELED,
                3, 5, 100L, null, null, null);
            when(billingService.cancelarAssinatura(orgId)).thenReturn(resposta);

            ResponseEntity<ApiResponse<SubscriptionResponse>> response = controller.cancelarAssinatura(orgId);

            assertThat(response.getBody().getData()).isEqualTo(resposta);
        }
    }

    @Nested
    @DisplayName("abrirPortal")
    class AbrirPortal {

        @Test
        @DisplayName("delega para o serviço de billing")
        void deveDelegarParaOServico() {
            UUID orgId = UUID.randomUUID();
            CheckoutResponse resposta = new CheckoutResponse("https://billing.stripe.com/portal");
            when(billingService.abrirPortal(orgId)).thenReturn(resposta);

            ResponseEntity<ApiResponse<CheckoutResponse>> response = controller.abrirPortal(orgId);

            assertThat(response.getBody().getData()).isEqualTo(resposta);
        }
    }
}
