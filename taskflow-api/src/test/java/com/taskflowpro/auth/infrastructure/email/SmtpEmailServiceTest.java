package com.taskflowpro.auth.infrastructure.email;

import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("SmtpEmailService")
class SmtpEmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    private SmtpEmailService smtpEmailService;

    @BeforeEach
    void setUp() {
        smtpEmailService = new SmtpEmailService(mailSender);
        ReflectionTestUtils.setField(smtpEmailService, "fromEmail", "noreply@taskflowpro.com");
        ReflectionTestUtils.setField(smtpEmailService, "frontendUrl", "https://app.taskflowpro.com");
        lenient().when(mailSender.createMimeMessage())
            .thenAnswer(invocation -> new MimeMessage((Session) null));
    }

    private String contentOf(MimeMessage message) throws Exception {
        return contentOf(message.getContent());
    }

    private String contentOf(Object content) throws Exception {
        if (content instanceof Multipart multipart) {
            return contentOf(multipart.getBodyPart(0).getContent());
        }
        return content.toString();
    }

    @Nested
    @DisplayName("sendEmailVerification")
    class SendEmailVerification {

        @Test
        @DisplayName("envia e-mail com assunto e link de verificação corretos")
        void deveEnviarEmailDeVerificacao() throws Exception {
            smtpEmailService.sendEmailVerification("dest@test.com", "Ana", "tok-123");

            ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
            verify(mailSender).send(captor.capture());
            MimeMessage sent = captor.getValue();

            assertThat(sent.getSubject()).isEqualTo("Confirme seu e-mail — TaskFlow Pro");
            assertThat(sent.getAllRecipients()[0].toString()).isEqualTo("dest@test.com");
            assertThat(contentOf(sent)).contains("Ana").contains("token=tok-123");
        }
    }

    @Nested
    @DisplayName("sendPasswordReset")
    class SendPasswordReset {

        @Test
        @DisplayName("envia e-mail com link de redefinição de senha")
        void deveEnviarRedefinicaoDeSenha() throws Exception {
            smtpEmailService.sendPasswordReset("dest@test.com", "Bruno", "reset-tok");

            ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
            verify(mailSender).send(captor.capture());
            MimeMessage sent = captor.getValue();

            assertThat(sent.getSubject()).isEqualTo("Redefinição de senha — TaskFlow Pro");
            assertThat(contentOf(sent)).contains("Bruno").contains("token=reset-tok");
        }
    }

    @Nested
    @DisplayName("sendWelcome")
    class SendWelcome {

        @Test
        @DisplayName("envia e-mail de boas vindas com link do dashboard")
        void deveEnviarBoasVindas() throws Exception {
            smtpEmailService.sendWelcome("dest@test.com", "Carla");

            ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
            verify(mailSender).send(captor.capture());
            MimeMessage sent = captor.getValue();

            assertThat(sent.getSubject()).isEqualTo("Bem-vindo ao TaskFlow Pro!");
            assertThat(contentOf(sent)).contains("Carla").contains("Gratuito");
        }
    }

    @Nested
    @DisplayName("sendInvitation")
    class SendInvitation {

        @Test
        @DisplayName("envia convite com nome da organização no assunto e corpo")
        void deveEnviarConvite() throws Exception {
            smtpEmailService.sendInvitation("dest@test.com", "Acme Inc", "https://app/invite/1");

            ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
            verify(mailSender).send(captor.capture());
            MimeMessage sent = captor.getValue();

            assertThat(sent.getSubject()).isEqualTo("Convite para Acme Inc — TaskFlow Pro");
            assertThat(contentOf(sent)).contains("Acme Inc").contains("https://app/invite/1");
        }
    }

    @Nested
    @DisplayName("sendTrialWillEnd")
    class SendTrialWillEnd {

        @Test
        @DisplayName("envia lembrete de trial com dias restantes no assunto")
        void deveEnviarLembreteDeTrial() throws Exception {
            smtpEmailService.sendTrialWillEnd("dest@test.com", "Davi", 3, "https://app/billing");

            ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
            verify(mailSender).send(captor.capture());
            MimeMessage sent = captor.getValue();

            assertThat(sent.getSubject()).isEqualTo("Seu trial do TaskFlow Pro expira em 3 dia(s)");
            assertThat(contentOf(sent)).contains("Davi").contains("https://app/billing");
        }
    }

    @Nested
    @DisplayName("sendPaymentFailed")
    class SendPaymentFailed {

        @Test
        @DisplayName("envia alerta de pagamento com link de atualização")
        void deveEnviarAlertaDePagamento() throws Exception {
            smtpEmailService.sendPaymentFailed("dest@test.com", "Elaine", "https://app/update-payment");

            ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
            verify(mailSender).send(captor.capture());
            MimeMessage sent = captor.getValue();

            assertThat(sent.getSubject()).isEqualTo("Ação necessária — pagamento do TaskFlow Pro falhou");
            assertThat(contentOf(sent)).contains("Elaine").contains("https://app/update-payment");
        }
    }

    @Nested
    @DisplayName("sendSubscriptionCanceled")
    class SendSubscriptionCanceled {

        @Test
        @DisplayName("envia aviso de cancelamento com link de reativação do dashboard")
        void deveEnviarCancelamento() throws Exception {
            smtpEmailService.sendSubscriptionCanceled("dest@test.com", "Fabio", "Org Fabio");

            ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
            verify(mailSender).send(captor.capture());
            MimeMessage sent = captor.getValue();

            assertThat(sent.getSubject()).isEqualTo("Assinatura do TaskFlow Pro cancelada");
            assertThat(contentOf(sent)).contains("Fabio")
                .contains("https://app.taskflowpro.com/dashboard/billing");
        }
    }

    @Nested
    @DisplayName("sendSubscriptionActivated")
    class SendSubscriptionActivated {

        @Test
        @DisplayName("envia confirmação de ativação com nome do plano no assunto")
        void deveEnviarAtivacao() throws Exception {
            smtpEmailService.sendSubscriptionActivated("dest@test.com", "Gisele", "BUSINESS");

            ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
            verify(mailSender).send(captor.capture());
            MimeMessage sent = captor.getValue();

            assertThat(sent.getSubject()).isEqualTo("Assinatura BUSINESS ativada — TaskFlow Pro");
            assertThat(contentOf(sent)).contains("Gisele");
        }
    }

    @Nested
    @DisplayName("sendTaskAssigned")
    class SendTaskAssigned {

        @Test
        @DisplayName("envia notificação de tarefa atribuída com título no assunto")
        void deveEnviarTarefaAtribuida() throws Exception {
            smtpEmailService.sendTaskAssigned(
                "dest@test.com", "Helio", "Corrigir bug", "Projeto Y", "https://app/task/9");

            ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
            verify(mailSender).send(captor.capture());
            MimeMessage sent = captor.getValue();

            assertThat(sent.getSubject()).isEqualTo("Tarefa atribuída: Corrigir bug");
            assertThat(contentOf(sent)).contains("Helio").contains("Projeto Y");
        }
    }

    @Nested
    @DisplayName("sendDueDateReminder")
    class SendDueDateReminder {

        @Test
        @DisplayName("envia lembrete de vencimento com data formatada")
        void deveEnviarLembreteDeVencimento() throws Exception {
            LocalDate dueDate = LocalDate.of(2026, 7, 10);

            smtpEmailService.sendDueDateReminder(
                "dest@test.com", "Ines", "Entregar relatório", dueDate, "https://app/task/5");

            ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
            verify(mailSender).send(captor.capture());
            MimeMessage sent = captor.getValue();

            assertThat(sent.getSubject()).isEqualTo("Lembrete: \"Entregar relatório\" vence amanhã");
            assertThat(contentOf(sent)).contains("Ines").contains("2026-07-10");
        }
    }
}
