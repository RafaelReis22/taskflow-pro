package com.taskflowpro.drip.application.service;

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

    private static final String STYLE_BTN_INDIGO =
        "display:inline-block;padding:12px 24px;background:#6366f1;"
        + "color:#fff;text-decoration:none;border-radius:8px;font-weight:600";
    private static final String STYLE_BTN_RED =
        "display:inline-block;padding:14px 28px;background:#dc2626;"
        + "color:#fff;text-decoration:none;border-radius:8px;font-weight:700;font-size:16px";
    private static final String STYLE_CARD =
        "padding:16px;border:1px solid #e2e8f0;border-radius:8px;background:#f8fafc";
    private static final String STYLE_WARN_BOX =
        "background:#fef3c7;border:1px solid #f59e0b;border-radius:12px;"
        + "padding:16px 20px;margin-bottom:24px";
    private static final String STYLE_SIDEBAR_INDIGO =
        "background:#f8fafc;border-left:4px solid #6366f1;border-radius:4px;"
        + "padding:16px;margin:16px 0";
    private static final String STYLE_SIDEBAR_AMBER =
        "background:#f8fafc;border-left:4px solid #f59e0b;border-radius:4px;"
        + "padding:16px;margin:16px 0";
    private static final String BODY_STYLE =
        "font-family:sans-serif;max-width:600px;margin:0 auto;padding:24px;color:#1e293b";

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:noreply@taskflowpro.com}")
    private String fromEmail;

    @Value("${app.frontend-url:http://localhost:3000}")
    private String frontendUrl;

    @Async
    public void sendDay3TipsEmail(String toEmail, String firstName) {
        send(toEmail,
            "Dica: convide seu time para o TaskFlow Pro",
            buildDay3Email(firstName));
    }

    @Async
    public void sendDay7FeatureEmail(String toEmail, String firstName) {
        send(toEmail,
            "Voce sabia? TaskFlow Pro tem exportacao e webhooks",
            buildDay7Email(firstName));
    }

    @Async
    public void sendDay12TrialEndingEmail(String toEmail, String firstName) {
        send(toEmail,
            "Seu trial expira em 2 dias — garanta seu plano agora",
            buildDay12Email(firstName));
    }

    @Async
    public void sendTaskAssigned(String toEmail, String firstName,
                                  String taskTitle, String projectName, String taskUrl) {
        send(toEmail,
            "Voce foi atribuido a uma tarefa — " + taskTitle,
            buildTaskAssignedEmail(firstName, taskTitle, projectName, taskUrl));
    }

    @Async
    public void sendDueDateReminder(String toEmail, String firstName,
                                     String taskTitle, String dueDate, String taskUrl) {
        send(toEmail,
            "Tarefa vence amanha: " + taskTitle,
            buildDueDateEmail(firstName, taskTitle, dueDate, taskUrl));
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

    private String wrap(String body) {
        return "<!DOCTYPE html><html lang=\"pt-BR\"><head><meta charset=\"UTF-8\"></head>"
            + "<body style=\"" + BODY_STYLE + "\">" + body + "</body></html>";
    }

    private String buildDay3Email(String firstName) {
        String membersUrl = frontendUrl + "/dashboard/settings/members";
        return wrap(
            "<h1 style=\"color:#6366f1\">Ola, " + firstName + "!</h1>"
            + "<p>Uma das funcionalidades mais poderosas do TaskFlow Pro e a"
            + " <strong>colaboracao em equipe</strong>.</p>"
            + "<p>Convide seu time e comece a atribuir tarefas em menos de 1 minuto:</p>"
            + "<ol style=\"line-height:2\">"
            + "<li>Acesse <strong>Configuracoes &rarr; Membros</strong></li>"
            + "<li>Clique em <strong>Convidar membro</strong></li>"
            + "<li>Digite o e-mail do seu colega</li>"
            + "</ol>"
            + "<a href=\"" + membersUrl + "\" style=\"" + STYLE_BTN_INDIGO + ";margin-top:8px\">"
            + "Convidar meu time &rarr;</a>"
            + "<p style=\"margin-top:24px;color:#64748b;font-size:13px\">"
            + "Qualquer duvida, responda este e-mail.</p>"
        );
    }

    private String buildDay7Email(String firstName) {
        return wrap(
            "<h1 style=\"color:#6366f1\">Recursos que voce talvez nao conheca</h1>"
            + "<p>Ola, " + firstName + "! Voce esta usando o TaskFlow Pro ha uma semana."
            + " Aqui estao 3 recursos que vao transformar sua produtividade:</p>"
            + "<table style=\"width:100%;border-collapse:collapse;margin:16px 0\">"
            + "<tr><td style=\"" + STYLE_CARD + "\">"
            + "<strong>Exportacao</strong><br>"
            + "<span style=\"color:#64748b;font-size:13px\">"
            + "Exporte tarefas em CSV ou PDF para relatorios e reunioes.</span>"
            + "</td></tr><tr><td style=\"height:8px\"></td></tr>"
            + "<tr><td style=\"" + STYLE_CARD + "\">"
            + "<strong>Webhooks</strong><br>"
            + "<span style=\"color:#64748b;font-size:13px\">"
            + "Integre com Slack, Notion, Zapier.</span>"
            + "</td></tr><tr><td style=\"height:8px\"></td></tr>"
            + "<tr><td style=\"" + STYLE_CARD + "\">"
            + "<strong>API Keys</strong><br>"
            + "<span style=\"color:#64748b;font-size:13px\">"
            + "Acesse a API do TaskFlow Pro programaticamente para automacoes.</span>"
            + "</td></tr></table>"
            + "<a href=\"" + frontendUrl + "/dashboard\" style=\"" + STYLE_BTN_INDIGO + "\">"
            + "Explorar recursos &rarr;</a>"
        );
    }

    private String buildDay12Email(String firstName) {
        return wrap(
            "<div style=\"" + STYLE_WARN_BOX + "\">"
            + "<strong style=\"color:#92400e\">Seu trial gratuito expira em 2 dias</strong></div>"
            + "<h1>Nao perca o que voce construiu, " + firstName + "</h1>"
            + "<p>Assine agora e continue com acesso completo a:</p>"
            + "<ul style=\"line-height:2;color:#475569\">"
            + "<li>Projetos ilimitados</li>"
            + "<li>Ate 20 membros por organizacao</li>"
            + "<li>5 GB de armazenamento</li>"
            + "<li>API Keys e Webhooks</li>"
            + "<li>Suporte prioritario</li>"
            + "</ul>"
            + "<a href=\"" + frontendUrl + "/dashboard/billing\" style=\"" + STYLE_BTN_RED + "\">"
            + "Assinar agora — R$79/mes &rarr;</a>"
            + "<p style=\"margin-top:20px;color:#64748b;font-size:13px\">"
            + "Apos o trial, sua conta continuara ativa no plano Gratuito.</p>"
        );
    }

    private String buildTaskAssignedEmail(String firstName, String taskTitle,
                                           String projectName, String taskUrl) {
        return wrap(
            "<h1 style=\"color:#6366f1\">Nova tarefa atribuida a voce</h1>"
            + "<p>Ola, <strong>" + firstName + "</strong>!"
            + " Uma tarefa foi atribuida a voce no TaskFlow Pro.</p>"
            + "<div style=\"" + STYLE_SIDEBAR_INDIGO + "\">"
            + "<p style=\"margin:0;font-weight:600\">" + taskTitle + "</p>"
            + "<p style=\"margin:4px 0 0;color:#64748b;font-size:13px\">Projeto: "
            + projectName + "</p></div>"
            + "<a href=\"" + taskUrl + "\" style=\"" + STYLE_BTN_INDIGO + "\">"
            + "Ver tarefa &rarr;</a>"
        );
    }

    private String buildDueDateEmail(String firstName, String taskTitle,
                                      String dueDate, String taskUrl) {
        return wrap(
            "<div style=\"" + STYLE_WARN_BOX + "\">"
            + "<strong style=\"color:#92400e\">Esta tarefa vence amanha</strong></div>"
            + "<p>Ola, <strong>" + firstName + "</strong>!"
            + " Voce tem uma tarefa vencendo amanha (" + dueDate + "):</p>"
            + "<div style=\"" + STYLE_SIDEBAR_AMBER + "\">"
            + "<p style=\"margin:0;font-weight:600\">" + taskTitle + "</p></div>"
            + "<a href=\"" + taskUrl + "\" style=\"" + STYLE_BTN_INDIGO + "\">"
            + "Ver tarefa &rarr;</a>"
        );
    }
}
