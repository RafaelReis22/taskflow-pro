package com.taskflowpro.drip.application.service;

import com.taskflowpro.shared.email.EmailTemplateBuilder;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class DripEmailSender {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:noreply@taskflowpro.com}")
    private String fromEmail;

    @Value("${app.frontend-url:http://localhost:3000}")
    private String frontendUrl;

    @Async
    public void sendDay3TipsEmail(String toEmail, String firstName) {
        String inviteUrl = frontendUrl + "/dashboard/members";
        send(toEmail,
            "Dica: convide seu time para o TaskFlow Pro",
            EmailTemplateBuilder.buildWelcomeDay3(firstName, inviteUrl));
    }

    @Async
    public void sendDay7FeatureEmail(String toEmail, String firstName) {
        String featuresUrl = frontendUrl + "/dashboard";
        send(toEmail,
            "Você sabia? TaskFlow Pro tem exportação e webhooks",
            EmailTemplateBuilder.buildWelcomeDay7(firstName, featuresUrl));
    }

    @Async
    public void sendDay12TrialEndingEmail(String toEmail, String firstName) {
        String upgradeUrl = frontendUrl + "/dashboard/billing";
        send(toEmail,
            "Seu trial expira em 2 dias — garanta seu plano agora",
            EmailTemplateBuilder.buildWelcomeDay12(firstName, 2, upgradeUrl));
    }

    @Async
    public void sendTaskAssigned(String toEmail, String firstName,
                                  String taskTitle, String projectName, String taskUrl) {
        send(toEmail,
            "Você foi atribuído a uma tarefa — " + taskTitle,
            EmailTemplateBuilder.buildTaskAssigned(firstName, taskTitle, projectName, taskUrl));
    }

    @Async
    public void sendDueDateReminder(String toEmail, String firstName,
                                     String taskTitle, String dueDate, String taskUrl) {
        send(toEmail,
            "Tarefa vence amanhã: " + taskTitle,
            EmailTemplateBuilder.buildDueDateReminder(firstName, taskTitle, dueDate, taskUrl));
    }

    private void send(String to, String subject, String html) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(message);
            log.debug("Drip email enviado para={}", to);
        } catch (MessagingException e) {
            log.error("Falha ao enviar drip email para={}: {}", to, e.getMessage());
        }
    }
}
