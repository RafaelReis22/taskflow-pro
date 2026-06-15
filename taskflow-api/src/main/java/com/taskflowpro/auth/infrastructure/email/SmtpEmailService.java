package com.taskflowpro.auth.infrastructure.email;

import com.taskflowpro.auth.application.port.out.EmailServicePort;
import com.taskflowpro.shared.email.EmailTemplateBuilder;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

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
        String url = frontendUrl + "/auth/verify-email?token=" + verificationToken;
        String html = EmailTemplateBuilder.buildEmailVerification(firstName, url);
        sendHtmlEmail(toEmail, "Confirme seu e-mail — TaskFlow Pro", html);
    }

    @Async
    @Override
    @CircuitBreaker(name = "emailService")
    @Retry(name = "emailRetry")
    public void sendPasswordReset(String toEmail, String firstName, String resetToken) {
        String url = frontendUrl + "/auth/reset-password?token=" + resetToken;
        String html = EmailTemplateBuilder.buildPasswordReset(firstName, url);
        sendHtmlEmail(toEmail, "Redefinição de senha — TaskFlow Pro", html);
    }

    @Async
    @Override
    @CircuitBreaker(name = "emailService")
    @Retry(name = "emailRetry")
    public void sendWelcome(String toEmail, String firstName) {
        String dashboardUrl = frontendUrl + "/dashboard";
        String html = EmailTemplateBuilder.buildSubscriptionActivated(
            firstName, "Gratuito", dashboardUrl);
        sendHtmlEmail(toEmail, "Bem-vindo ao TaskFlow Pro!", html);
    }

    @Async
    @Override
    @CircuitBreaker(name = "emailService")
    @Retry(name = "emailRetry")
    public void sendInvitation(String toEmail, String organizationName, String inviteLink) {
        String html = EmailTemplateBuilder.buildInvitation("Sua equipe", organizationName, inviteLink);
        sendHtmlEmail(toEmail, "Convite para " + organizationName + " — TaskFlow Pro", html);
    }

    @Async
    @Override
    @CircuitBreaker(name = "emailService")
    @Retry(name = "emailRetry")
    public void sendTrialWillEnd(String toEmail, String firstName, int daysLeft, String billingUrl) {
        String html = EmailTemplateBuilder.buildTrialExpiringSoon(firstName, daysLeft, billingUrl);
        sendHtmlEmail(toEmail, "Seu trial do TaskFlow Pro expira em " + daysLeft + " dia(s)", html);
    }

    @Async
    @Override
    @CircuitBreaker(name = "emailService")
    @Retry(name = "emailRetry")
    public void sendPaymentFailed(String toEmail, String firstName, String updatePaymentUrl) {
        String html = EmailTemplateBuilder.buildPaymentFailed(firstName, updatePaymentUrl);
        sendHtmlEmail(toEmail, "Ação necessária — pagamento do TaskFlow Pro falhou", html);
    }

    @Async
    @Override
    @CircuitBreaker(name = "emailService")
    @Retry(name = "emailRetry")
    public void sendSubscriptionCanceled(String toEmail, String firstName, String orgName) {
        String reactivateUrl = frontendUrl + "/dashboard/billing";
        String html = EmailTemplateBuilder.buildSubscriptionCanceled(firstName, reactivateUrl);
        sendHtmlEmail(toEmail, "Assinatura do TaskFlow Pro cancelada", html);
    }

    @Async
    @Override
    @CircuitBreaker(name = "emailService")
    @Retry(name = "emailRetry")
    public void sendSubscriptionActivated(String toEmail, String firstName, String planName) {
        String dashboardUrl = frontendUrl + "/dashboard";
        String html = EmailTemplateBuilder.buildSubscriptionActivated(firstName, planName, dashboardUrl);
        sendHtmlEmail(toEmail, "Assinatura " + planName + " ativada — TaskFlow Pro", html);
    }

    @Async
    @Override
    @CircuitBreaker(name = "emailService")
    @Retry(name = "emailRetry")
    public void sendTaskAssigned(String toEmail, String firstName, String taskTitle,
                                  String projectName, String taskUrl) {
        String html = EmailTemplateBuilder.buildTaskAssigned(firstName, taskTitle, projectName, taskUrl);
        sendHtmlEmail(toEmail, "Tarefa atribuída: " + taskTitle, html);
    }

    @Async
    @Override
    @CircuitBreaker(name = "emailService")
    @Retry(name = "emailRetry")
    public void sendDueDateReminder(String toEmail, String firstName, String taskTitle,
                                     LocalDate dueDate, String taskUrl) {
        String html = EmailTemplateBuilder.buildDueDateReminder(
            firstName, taskTitle, dueDate.toString(), taskUrl);
        sendHtmlEmail(toEmail, "Lembrete: \"" + taskTitle + "\" vence amanhã", html);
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
}
