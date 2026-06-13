package com.taskflowpro.auth.infrastructure.email;

import com.taskflowpro.auth.application.port.out.EmailServicePort;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.time.LocalDate;

@Slf4j
@Service
@RequiredArgsConstructor
public class SmtpEmailService implements EmailServicePort {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:noreply@taskflowpro.com}")
    private String fromEmail;

    @Value("${app.frontend-url:http://localhost:3000}")
    private String frontendUrl;

    @Async
    @Override
    @CircuitBreaker(name = "emailService")
    @Retry(name = "emailRetry")
    public void sendEmailVerification(String toEmail, String firstName, String verificationToken) {
        String verificationUrl = frontendUrl + "/auth/verify-email?token=" + verificationToken;
        String html = buildVerificationEmail(firstName, verificationUrl);
        sendHtmlEmail(toEmail, "Confirme seu e-mail — TaskFlow Pro", html);
    }

    @Async
    @Override
    @CircuitBreaker(name = "emailService")
    @Retry(name = "emailRetry")
    public void sendPasswordReset(String toEmail, String firstName, String resetToken) {
        String resetUrl = frontendUrl + "/auth/reset-password?token=" + resetToken;
        String html = buildPasswordResetEmail(firstName, resetUrl);
        sendHtmlEmail(toEmail, "Redefinição de senha — TaskFlow Pro", html);
    }

    private void sendHtmlEmail(String to, String subject, String htmlBody) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            mailSender.send(message);
            log.debug("E-mail enviado para: {}", to);
        } catch (MessagingException e) {
            log.error("Falha ao enviar e-mail para {}: {}", to, e.getMessage());
            throw new RuntimeException("Falha ao enviar e-mail", e);
        }
    }

    private String buildVerificationEmail(String firstName, String verificationUrl) {
        return """
            <!DOCTYPE html>
            <html lang="pt-BR">
            <head><meta charset="UTF-8"><title>Confirme seu e-mail</title></head>
            <body style="font-family:sans-serif;max-width:600px;margin:0 auto;padding:24px">
              <h1 style="color:#1e293b">Olá, %s!</h1>
              <p>Obrigado por se cadastrar no <strong>TaskFlow Pro</strong>.</p>
              <p>Clique no botão abaixo para confirmar seu e-mail:</p>
              <a href="%s"
                 style="display:inline-block;padding:12px 24px;background:#6366f1;color:#fff;
                        text-decoration:none;border-radius:6px;font-weight:600">
                Confirmar e-mail
              </a>
              <p style="margin-top:24px;color:#64748b;font-size:14px">
                O link expira em 24 horas. Se não foi você, ignore este e-mail.
              </p>
            </body>
            </html>
            """.formatted(firstName, verificationUrl);
    }

    @Async
    @Override
    @CircuitBreaker(name = "emailService")
    @Retry(name = "emailRetry")
    public void sendWelcome(String toEmail, String firstName) {
        String html = """
            <!DOCTYPE html>
            <html lang="pt-BR">
            <head><meta charset="UTF-8"><title>Bem-vindo ao TaskFlow Pro</title></head>
            <body style="font-family:sans-serif;max-width:600px;margin:0 auto;padding:24px">
              <h1 style="color:#1e293b">Bem-vindo, %s!</h1>
              <p>Sua conta no <strong>TaskFlow Pro</strong> está ativa. Comece a organizar seus projetos agora.</p>
              <a href="%s/onboarding"
                 style="display:inline-block;padding:12px 24px;background:#6366f1;color:#fff;
                        text-decoration:none;border-radius:6px;font-weight:600">
                Começar agora
              </a>
              <p style="margin-top:24px;color:#64748b;font-size:14px">
                Se precisar de ajuda, acesse nossa documentação ou entre em contato.
              </p>
            </body>
            </html>
            """.formatted(firstName, frontendUrl);
        sendHtmlEmail(toEmail, "Bem-vindo ao TaskFlow Pro!", html);
    }

    @Async
    @Override
    @CircuitBreaker(name = "emailService")
    @Retry(name = "emailRetry")
    public void sendInvitation(String toEmail, String organizationName, String inviteLink) {
        String html = buildInvitationEmail(organizationName, inviteLink);
        sendHtmlEmail(toEmail, "Você foi convidado para " + organizationName + " — TaskFlow Pro", html);
    }

    private String buildInvitationEmail(String organizationName, String inviteLink) {
        return """
            <!DOCTYPE html>
            <html lang="pt-BR">
            <head><meta charset="UTF-8"><title>Convite TaskFlow Pro</title></head>
            <body style="font-family:sans-serif;max-width:600px;margin:0 auto;padding:24px">
              <h1 style="color:#1e293b">Você foi convidado!</h1>
              <p>Você recebeu um convite para entrar na organização <strong>%s</strong> no TaskFlow Pro.</p>
              <a href="%s"
                 style="display:inline-block;padding:12px 24px;background:#6366f1;color:#fff;
                        text-decoration:none;border-radius:6px;font-weight:600">
                Aceitar convite
              </a>
              <p style="margin-top:24px;color:#64748b;font-size:14px">
                O convite expira em 7 dias. Se você não esperava este convite, ignore este e-mail.
              </p>
            </body>
            </html>
            """.formatted(organizationName, inviteLink);
    }

    private String buildPasswordResetEmail(String firstName, String resetUrl) {
        return """
            <!DOCTYPE html>
            <html lang="pt-BR">
            <head><meta charset="UTF-8"><title>Redefinição de senha</title></head>
            <body style="font-family:sans-serif;max-width:600px;margin:0 auto;padding:24px">
              <h1 style="color:#1e293b">Olá, %s!</h1>
              <p>Recebemos uma solicitação para redefinir sua senha no <strong>TaskFlow Pro</strong>.</p>
              <a href="%s"
                 style="display:inline-block;padding:12px 24px;background:#6366f1;color:#fff;
                        text-decoration:none;border-radius:6px;font-weight:600">
                Redefinir senha
              </a>
              <p style="margin-top:24px;color:#64748b;font-size:14px">
                O link expira em 1 hora. Se não foi você, ignore este e-mail e sua senha permanecerá inalterada.
              </p>
            </body>
            </html>
            """.formatted(firstName, resetUrl);
    }

    @Async
    @Override
    @CircuitBreaker(name = "emailService")
    @Retry(name = "emailRetry")
    public void sendTrialWillEnd(String toEmail, String firstName, int daysLeft, String billingUrl) {
        String html = """
            <!DOCTYPE html><html lang="pt-BR"><head><meta charset="UTF-8"><title>Trial expirando</title></head>
            <body style="font-family:sans-serif;max-width:600px;margin:0 auto;padding:24px">
              <h1 style="color:#1e293b">Olá, %s — seu trial expira em %d dia(s)!</h1>
              <p>Aproveite todos os recursos do <strong>TaskFlow Pro</strong> assinando antes que o trial termine.</p>
              <a href="%s" style="display:inline-block;padding:12px 24px;background:#6366f1;color:#fff;text-decoration:none;border-radius:6px;font-weight:600">
                Assinar agora
              </a>
              <p style="margin-top:24px;color:#64748b;font-size:14px">
                Após o trial, sua conta continuará ativa no plano Gratuito.</p>
            </body></html>
            """.formatted(firstName, daysLeft, billingUrl);
        sendHtmlEmail(toEmail, "Seu trial do TaskFlow Pro expira em " + daysLeft + " dia(s)", html);
    }

    @Async
    @Override
    @CircuitBreaker(name = "emailService")
    @Retry(name = "emailRetry")
    public void sendPaymentFailed(String toEmail, String firstName, String updatePaymentUrl) {
        String html = """
            <!DOCTYPE html><html lang="pt-BR"><head><meta charset="UTF-8"><title>Pagamento falhou</title></head>
            <body style="font-family:sans-serif;max-width:600px;margin:0 auto;padding:24px">
              <h1 style="color:#dc2626">Olá, %s — há um problema com seu pagamento</h1>
              <p>Não conseguimos processar o pagamento da sua assinatura do <strong>TaskFlow Pro</strong>.</p>
              <p>Atualize seu método de pagamento para continuar usando o plano pago.</p>
              <a href="%s" style="display:inline-block;padding:12px 24px;background:#dc2626;color:#fff;text-decoration:none;border-radius:6px;font-weight:600">
                Atualizar pagamento
              </a>
              <p style="margin-top:24px;color:#64748b;font-size:14px">
                Se não atualizarmos o pagamento em breve, sua conta pode ser rebaixada.</p>
            </body></html>
            """.formatted(firstName, updatePaymentUrl);
        sendHtmlEmail(toEmail, "Ação necessária — pagamento do TaskFlow Pro falhou", html);
    }

    @Async
    @Override
    @CircuitBreaker(name = "emailService")
    @Retry(name = "emailRetry")
    public void sendSubscriptionCanceled(String toEmail, String firstName, String orgName) {
        String html = """
            <!DOCTYPE html><html lang="pt-BR"><head><meta charset="UTF-8"><title>Assinatura cancelada</title></head>
            <body style="font-family:sans-serif;max-width:600px;margin:0 auto;padding:24px">
              <h1 style="color:#1e293b">Olá, %s</h1>
              <p>A assinatura da organização <strong>%s</strong> foi cancelada.
                Sua conta foi movida para o plano Gratuito.</p>
              <a href="%s/dashboard/billing" style="display:inline-block;padding:12px 24px;background:#6366f1;color:#fff;text-decoration:none;border-radius:6px;font-weight:600">
                Reativar assinatura
              </a>
            </body></html>
            """.formatted(firstName, orgName, frontendUrl);
        sendHtmlEmail(toEmail, "Assinatura do TaskFlow Pro cancelada", html);
    }

    @Async
    @Override
    @CircuitBreaker(name = "emailService")
    @Retry(name = "emailRetry")
    public void sendSubscriptionActivated(String toEmail, String firstName, String planName) {
        String html = """
            <!DOCTYPE html><html lang="pt-BR"><head><meta charset="UTF-8"><title>Assinatura ativa</title></head>
            <body style="font-family:sans-serif;max-width:600px;margin:0 auto;padding:24px">
              <h1 style="color:#1e293b">Bem-vindo ao plano %s, %s!</h1>
              <p>Sua assinatura do <strong>TaskFlow Pro</strong> está ativa. Aproveite todos os recursos.</p>
              <a href="%s/dashboard" style="display:inline-block;padding:12px 24px;background:#6366f1;color:#fff;text-decoration:none;border-radius:6px;font-weight:600">
                Acessar dashboard
              </a>
            </body></html>
            """.formatted(planName, firstName, frontendUrl);
        sendHtmlEmail(toEmail, "Assinatura " + planName + " ativada — TaskFlow Pro", html);
    }

    @Async
    @Override
    @CircuitBreaker(name = "emailService")
    @Retry(name = "emailRetry")
    public void sendTaskAssigned(String toEmail, String firstName, String taskTitle,
                                 String projectName, String taskUrl) {
        String html = """
            <!DOCTYPE html><html lang="pt-BR"><head><meta charset="UTF-8"></head>
            <body style="font-family:sans-serif;max-width:600px;margin:0 auto;padding:24px">
              <h1 style="color:#1e293b">Olá, %s!</h1>
              <p>A tarefa <strong>"%s"</strong> foi atribuída a você no projeto <strong>%s</strong>.</p>
              <a href="%s" style="display:inline-block;padding:12px 24px;background:#6366f1;color:#fff;text-decoration:none;border-radius:6px;font-weight:600">
                Ver tarefa
              </a>
            </body></html>
            """.formatted(firstName, taskTitle, projectName, taskUrl);
        sendHtmlEmail(toEmail, "Tarefa atribuída: " + taskTitle, html);
    }

    @Async
    @Override
    @CircuitBreaker(name = "emailService")
    @Retry(name = "emailRetry")
    public void sendDueDateReminder(String toEmail, String firstName, String taskTitle,
                                    LocalDate dueDate, String taskUrl) {
        String html = """
            <!DOCTYPE html><html lang="pt-BR"><head><meta charset="UTF-8"></head>
            <body style="font-family:sans-serif;max-width:600px;margin:0 auto;padding:24px">
              <h1 style="color:#dc2626">Olá, %s — tarefa vencendo amanhã!</h1>
              <p>A tarefa <strong>"%s"</strong> vence em <strong>%s</strong>.</p>
              <a href="%s" style="display:inline-block;padding:12px 24px;background:#dc2626;color:#fff;text-decoration:none;border-radius:6px;font-weight:600">
                Ver tarefa
              </a>
            </body></html>
            """.formatted(firstName, taskTitle, dueDate.toString(), taskUrl);
        sendHtmlEmail(toEmail, "Lembrete: \"" + taskTitle + "\" vence amanhã", html);
    }
}
