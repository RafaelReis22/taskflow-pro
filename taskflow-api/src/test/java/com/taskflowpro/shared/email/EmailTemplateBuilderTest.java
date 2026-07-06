package com.taskflowpro.shared.email;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("EmailTemplateBuilder")
class EmailTemplateBuilderTest {

    @Nested
    @DisplayName("buildTrialExpiringSoon")
    class BuildTrialExpiringSoon {

        @Test
        @DisplayName("usa singular 'dia' quando resta 1 dia")
        void deveUsarSingularQuandoRestaUmDia() {
            String html = EmailTemplateBuilder.buildTrialExpiringSoon("Ana", 1, "https://app/upgrade");

            assertThat(html).contains("expira em 1 dia!");
            assertThat(html).contains("Ana");
            assertThat(html).contains("https://app/upgrade");
            assertThat(html).contains("Assinar agora");
        }

        @Test
        @DisplayName("usa plural 'dias' quando restam vários dias")
        void deveUsarPluralQuandoRestamVariosDias() {
            String html = EmailTemplateBuilder.buildTrialExpiringSoon("Bia", 5, "https://app/upgrade");

            assertThat(html).contains("expira em 5 dias!");
            assertThat(html).contains("Não perca o acesso, Bia!");
        }
    }

    @Nested
    @DisplayName("buildPaymentFailed")
    class BuildPaymentFailed {

        @Test
        @DisplayName("inclui nome, mensagem de alerta e link de atualização")
        void deveIncluirDadosDoPagamento() {
            String html = EmailTemplateBuilder.buildPaymentFailed("Carlos", "https://app/pay");

            assertThat(html).contains("Carlos");
            assertThat(html).contains("https://app/pay");
            assertThat(html).contains("Atualizar pagamento");
            assertThat(html).contains("Problema com seu pagamento");
        }
    }

    @Nested
    @DisplayName("buildSubscriptionCanceled")
    class BuildSubscriptionCanceled {

        @Test
        @DisplayName("inclui nome e link de reativação")
        void deveIncluirDadosDeCancelamento() {
            String html = EmailTemplateBuilder.buildSubscriptionCanceled("Diana", "https://app/reactivate");

            assertThat(html).contains("Olá, Diana");
            assertThat(html).contains("https://app/reactivate");
            assertThat(html).contains("Reativar assinatura");
        }
    }

    @Nested
    @DisplayName("buildSubscriptionActivated")
    class BuildSubscriptionActivated {

        @Test
        @DisplayName("inclui nome do plano, usuário e link do dashboard")
        void deveIncluirDadosDaAtivacao() {
            String html = EmailTemplateBuilder.buildSubscriptionActivated("Elias", "PRO", "https://app/dashboard");

            assertThat(html).contains("plano PRO, Elias!");
            assertThat(html).contains("https://app/dashboard");
            assertThat(html).contains("Acessar dashboard");
        }
    }

    @Nested
    @DisplayName("buildEmailVerification")
    class BuildEmailVerification {

        @Test
        @DisplayName("inclui saudação e link de confirmação")
        void deveIncluirDadosDeVerificacao() {
            String html = EmailTemplateBuilder.buildEmailVerification("Fernanda", "https://app/verify?token=abc");

            assertThat(html).contains("Olá, Fernanda!");
            assertThat(html).contains("https://app/verify?token=abc");
            assertThat(html).contains("Confirmar e-mail");
        }
    }

    @Nested
    @DisplayName("buildPasswordReset")
    class BuildPasswordReset {

        @Test
        @DisplayName("inclui saudação e link de redefinição")
        void deveIncluirDadosDeRedefinicao() {
            String html = EmailTemplateBuilder.buildPasswordReset("Gustavo", "https://app/reset?token=xyz");

            assertThat(html).contains("Olá, Gustavo!");
            assertThat(html).contains("https://app/reset?token=xyz");
            assertThat(html).contains("Redefinir senha");
        }
    }

    @Nested
    @DisplayName("buildInvitation")
    class BuildInvitation {

        @Test
        @DisplayName("inclui nome do convidador, organização e escapa HTML perigoso")
        void deveEscaparCaracteresPerigosos() {
            String html = EmailTemplateBuilder.buildInvitation(
                "<script>Hugo</script>", "Acme & Co", "https://app/accept");

            assertThat(html).doesNotContain("<script>Hugo</script>");
            assertThat(html).contains("&lt;script&gt;Hugo&lt;/script&gt;");
            assertThat(html).contains("Acme &amp; Co");
            assertThat(html).contains("https://app/accept");
            assertThat(html).contains("Aceitar convite");
        }
    }

    @Nested
    @DisplayName("buildTaskAssigned")
    class BuildTaskAssigned {

        @Test
        @DisplayName("inclui nome do responsável, tarefa e projeto")
        void deveIncluirDadosDaTarefa() {
            String html = EmailTemplateBuilder.buildTaskAssigned(
                "Ivo", "Corrigir bug crítico", "Projeto X", "https://app/task/1");

            assertThat(html).contains("Ivo");
            assertThat(html).contains("Corrigir bug crítico");
            assertThat(html).contains("Projeto: Projeto X");
            assertThat(html).contains("https://app/task/1");
        }
    }

    @Nested
    @DisplayName("buildDueDateReminder")
    class BuildDueDateReminder {

        @Test
        @DisplayName("inclui nome, tarefa, data de vencimento e escapa entradas")
        void deveIncluirDadosDoLembrete() {
            String html = EmailTemplateBuilder.buildDueDateReminder(
                "Julia", "Entregar <relatório>", "2026-07-10", "https://app/task/2");

            assertThat(html).contains("Olá, Julia!");
            assertThat(html).contains("2026-07-10");
            assertThat(html).contains("Entregar &lt;relatório&gt;");
            assertThat(html).contains("https://app/task/2");
        }
    }

    @Nested
    @DisplayName("buildWelcomeDay3 / buildWelcomeDay7 / buildWelcomeDay12")
    class DripEmails {

        @Test
        @DisplayName("buildWelcomeDay3 inclui convite para o time")
        void deveIncluirConviteParaTime() {
            String html = EmailTemplateBuilder.buildWelcomeDay3("Karla", "https://app/invite");

            assertThat(html).contains("Olá, Karla!");
            assertThat(html).contains("https://app/invite");
            assertThat(html).contains("Convidar meu time");
        }

        @Test
        @DisplayName("buildWelcomeDay7 lista recursos de exportação e webhooks")
        void deveListarRecursos() {
            String html = EmailTemplateBuilder.buildWelcomeDay7("Leo", "https://app/features");

            assertThat(html).contains("Leo");
            assertThat(html).contains("Exportação");
            assertThat(html).contains("Webhooks");
            assertThat(html).contains("https://app/features");
        }

        @Test
        @DisplayName("buildWelcomeDay12 usa singular quando resta 1 dia")
        void deveUsarSingularNoDia12() {
            String html = EmailTemplateBuilder.buildWelcomeDay12("Mara", 1, "https://app/upgrade");

            assertThat(html).contains("expira em 1 dia!");
            assertThat(html).contains("Mara");
        }

        @Test
        @DisplayName("buildWelcomeDay12 usa plural quando restam vários dias")
        void deveUsarPluralNoDia12() {
            String html = EmailTemplateBuilder.buildWelcomeDay12("Nina", 3, "https://app/upgrade");

            assertThat(html).contains("expira em 3 dias!");
        }
    }
}
