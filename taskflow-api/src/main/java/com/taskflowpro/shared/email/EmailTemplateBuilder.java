package com.taskflowpro.shared.email;

public final class EmailTemplateBuilder {

    private static final String COLOR_PRIMARY = "#4f46e5";
    private static final String COLOR_DANGER = "#dc2626";
    private static final String COLOR_TEXT = "#1e293b";
    private static final String COLOR_MUTED = "#64748b";
    private static final String COLOR_BG = "#f4f4f5";
    private static final String COLOR_CARD = "#ffffff";
    private static final String COLOR_BORDER = "#e2e8f0";
    private static final String COLOR_WARNING_BG = "#fef3c7";
    private static final String COLOR_WARNING_BORDER = "#f59e0b";

    private static final String STYLE_BTN =
        "display:inline-block;padding:12px 24px;background:" + COLOR_PRIMARY
        + ";color:#ffffff;text-decoration:none;border-radius:6px;"
        + "font-weight:600;font-family:Arial,Helvetica,sans-serif;font-size:14px";
    private static final String STYLE_BTN_DANGER =
        "display:inline-block;padding:12px 24px;background:" + COLOR_DANGER
        + ";color:#ffffff;text-decoration:none;border-radius:6px;"
        + "font-weight:600;font-family:Arial,Helvetica,sans-serif;font-size:14px";

    private EmailTemplateBuilder() {
    }

    public static String buildTrialExpiringSoon(String firstName, int daysLeft, String upgradeUrl) {
        String dayLabel = daysLeft == 1 ? "dia" : "dias";
        String body = warning("Seu trial expira em " + daysLeft + " " + dayLabel + "!")
            + heading("Não perca o acesso, " + firstName + "!")
            + text("Seu período de trial do <strong>TaskFlow Pro</strong> está chegando ao fim. "
                + "Assine agora e mantenha o acesso completo a todos os recursos.")
            + featureList(
                "Projetos e tarefas ilimitados",
                "Colaboração em equipe com até 20 membros",
                "API Keys, Webhooks e integrações",
                "Suporte prioritário"
            )
            + cta("Assinar agora — R$79/mês", upgradeUrl);
        return wrap("Trial expirando — TaskFlow Pro", body);
    }

    public static String buildPaymentFailed(String firstName, String updatePaymentUrl) {
        String body = warning("Problema com seu pagamento")
            + heading("Olá, " + firstName + " — ação necessária")
            + text("Não conseguimos processar o pagamento da sua assinatura do "
                + "<strong>TaskFlow Pro</strong>. Por favor, atualize seu método de pagamento "
                + "para continuar usando o plano pago.")
            + ctaDanger("Atualizar pagamento", updatePaymentUrl)
            + muted("Se não houver atualização em breve, sua conta será movida para o plano Gratuito.");
        return wrap("Pagamento falhou — Ação necessária", body);
    }

    public static String buildSubscriptionCanceled(String firstName, String reactivateUrl) {
        String body = heading("Olá, " + firstName)
            + text("Sua assinatura do <strong>TaskFlow Pro</strong> foi cancelada. "
                + "Sua conta agora está no plano Gratuito.")
            + text("Você pode reativar sua assinatura a qualquer momento para recuperar "
                + "o acesso a todos os recursos premium.")
            + cta("Reativar assinatura", reactivateUrl)
            + muted("Seus dados e projetos estão preservados.");
        return wrap("Assinatura cancelada — TaskFlow Pro", body);
    }

    public static String buildSubscriptionActivated(String firstName, String planName,
            String dashboardUrl) {
        String body = heading("Bem-vindo ao plano " + planName + ", " + firstName + "!")
            + text("Sua assinatura do <strong>TaskFlow Pro</strong> está ativa. "
                + "Agora você tem acesso completo a todos os recursos do plano " + planName + ".")
            + featureList(
                "Projetos e tarefas ilimitados",
                "Colaboração em equipe",
                "API Keys e Webhooks",
                "Suporte prioritário"
            )
            + cta("Acessar dashboard", dashboardUrl);
        return wrap("Assinatura " + planName + " ativada!", body);
    }

    public static String buildEmailVerification(String firstName, String verificationUrl) {
        String body = heading("Olá, " + firstName + "!")
            + text("Obrigado por se cadastrar no <strong>TaskFlow Pro</strong>. "
                + "Clique no botão abaixo para confirmar seu e-mail e ativar sua conta.")
            + cta("Confirmar e-mail", verificationUrl)
            + muted("O link expira em 24 horas. Se não foi você, ignore este e-mail.");
        return wrap("Confirme seu e-mail — TaskFlow Pro", body);
    }

    public static String buildPasswordReset(String firstName, String resetUrl) {
        String body = heading("Olá, " + firstName + "!")
            + text("Recebemos uma solicitação para redefinir a senha da sua conta no "
                + "<strong>TaskFlow Pro</strong>.")
            + cta("Redefinir senha", resetUrl)
            + muted("O link expira em 1 hora. Se não foi você, ignore este e-mail — "
                + "sua senha permanecerá inalterada.");
        return wrap("Redefinição de senha — TaskFlow Pro", body);
    }

    public static String buildInvitation(String inviterName, String orgName, String acceptUrl) {
        String body = heading("Você foi convidado!")
            + text("<strong>" + escape(inviterName) + "</strong> convidou você para entrar na "
                + "organização <strong>" + escape(orgName) + "</strong> no TaskFlow Pro.")
            + text("Clique no botão abaixo para aceitar o convite e começar a colaborar.")
            + cta("Aceitar convite", acceptUrl)
            + muted("O convite expira em 7 dias. Se você não esperava este e-mail, ignore-o.");
        return wrap("Convite para " + orgName + " — TaskFlow Pro", body);
    }

    public static String buildTaskAssigned(String assigneeName, String taskTitle,
            String projectName, String taskUrl) {
        String body = heading("Nova tarefa atribuída a você!")
            + text("Olá, <strong>" + escape(assigneeName) + "</strong>! "
                + "Uma tarefa foi atribuída a você no TaskFlow Pro.")
            + infoBox(
                "<strong>" + escape(taskTitle) + "</strong><br>"
                + "<span style=\"color:" + COLOR_MUTED + ";font-size:13px\">Projeto: "
                + escape(projectName) + "</span>"
            )
            + cta("Ver tarefa", taskUrl);
        return wrap("Tarefa atribuída: " + taskTitle, body);
    }

    public static String buildDueDateReminder(String firstName, String taskTitle,
            String dueDate, String taskUrl) {
        String body = warning("Esta tarefa vence amanhã (" + escape(dueDate) + ")")
            + heading("Olá, " + escape(firstName) + "!")
            + text("Uma das suas tarefas está vencendo amanhã. Não deixe para a última hora!")
            + infoBox("<strong>" + escape(taskTitle) + "</strong>")
            + cta("Ver tarefa", taskUrl);
        return wrap("Lembrete: \"" + taskTitle + "\" vence amanhã", body);
    }

    public static String buildWelcomeDay3(String firstName, String inviteUrl) {
        String body = heading("Olá, " + escape(firstName) + "!")
            + text("Uma das funcionalidades mais poderosas do TaskFlow Pro é a "
                + "<strong>colaboração em equipe</strong>. Convide seu time e comece a "
                + "atribuir tarefas em menos de 1 minuto.")
            + "<ol style=\"line-height:2;color:" + COLOR_TEXT + ";"
            + "font-family:Arial,Helvetica,sans-serif;padding-left:20px;margin:16px 0\">"
            + "<li>Acesse <strong>Configurações → Membros</strong></li>"
            + "<li>Clique em <strong>Convidar membro</strong></li>"
            + "<li>Digite o e-mail do seu colega</li>"
            + "</ol>"
            + cta("Convidar meu time →", inviteUrl);
        return wrap("Dica: convide seu time para o TaskFlow Pro", body);
    }

    public static String buildWelcomeDay7(String firstName, String featuresUrl) {
        String body = heading("Recursos que você talvez não conheça")
            + text("Olá, <strong>" + escape(firstName) + "</strong>! "
                + "Você está usando o TaskFlow Pro há uma semana. "
                + "Aqui estão 3 recursos que vão transformar sua produtividade:")
            + featureCard("📤 Exportação",
                "Exporte tarefas em CSV ou PDF para relatórios e reuniões.")
            + featureCard("🔗 Webhooks",
                "Integre com Slack, Notion, Zapier e qualquer ferramenta com HTTP.")
            + featureCard("🔑 API Keys",
                "Acesse a API do TaskFlow Pro programaticamente para automações.")
            + cta("Explorar recursos →", featuresUrl);
        return wrap("Você sabia? TaskFlow Pro tem exportação e webhooks", body);
    }

    public static String buildWelcomeDay12(String firstName, int daysLeft, String upgradeUrl) {
        String dayLabel = daysLeft == 1 ? "dia" : "dias";
        String body = warning("Seu trial gratuito expira em " + daysLeft + " " + dayLabel + "!")
            + heading("Não perca o que você construiu, " + escape(firstName) + "!")
            + text("Assine agora e continue com acesso completo a:")
            + featureList(
                "Projetos ilimitados",
                "Até 20 membros por organização",
                "5 GB de armazenamento",
                "API Keys e Webhooks",
                "Suporte prioritário"
            )
            + ctaDanger("Assinar agora — R$79/mês →", upgradeUrl)
            + muted("Após o trial, sua conta continuará ativa no plano Gratuito.");
        return wrap("Seu trial expira em breve — garanta seu plano", body);
    }

    // ── private helpers ──────────────────────────────────────────────────────

    private static String wrap(String title, String body) {
        return "<!DOCTYPE html>"
            + "<html lang=\"pt-BR\"><head><meta charset=\"UTF-8\">"
            + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
            + "<title>" + escape(title) + "</title></head>"
            + "<body style=\"margin:0;padding:0;background:" + COLOR_BG + "\">"
            + "<table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\""
            + " style=\"background:" + COLOR_BG + ";padding:32px 16px\">"
            + "<tr><td align=\"center\">"
            + "<table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\""
            + " style=\"max-width:580px;background:" + COLOR_CARD
            + ";border-radius:8px;overflow:hidden;"
            + "border:1px solid " + COLOR_BORDER + "\">"
            + header()
            + "<tr><td style=\"padding:32px 40px\">"
            + body
            + "</td></tr>"
            + footer()
            + "</table>"
            + "</td></tr></table>"
            + "</body></html>";
    }

    private static String header() {
        return "<tr><td style=\"background:" + COLOR_PRIMARY + ";padding:24px 40px\">"
            + "<span style=\"font-family:Arial,Helvetica,sans-serif;font-size:22px;"
            + "font-weight:700;color:#ffffff;letter-spacing:-0.5px\">"
            + "TaskFlow Pro</span>"
            + "</td></tr>";
    }

    private static String footer() {
        return "<tr><td style=\"background:#f8fafc;border-top:1px solid " + COLOR_BORDER
            + ";padding:20px 40px;text-align:center\">"
            + "<p style=\"margin:0;font-family:Arial,Helvetica,sans-serif;font-size:12px;"
            + "color:" + COLOR_MUTED + "\">"
            + "© 2026 TaskFlow Pro. Todos os direitos reservados."
            + "</p></td></tr>";
    }

    private static String heading(String text) {
        return "<h1 style=\"margin:0 0 16px;font-family:Arial,Helvetica,sans-serif;"
            + "font-size:24px;font-weight:700;color:" + COLOR_TEXT + ";line-height:1.3\">"
            + text + "</h1>";
    }

    private static String text(String content) {
        return "<p style=\"margin:0 0 16px;font-family:Arial,Helvetica,sans-serif;"
            + "font-size:15px;color:" + COLOR_TEXT + ";line-height:1.6\">"
            + content + "</p>";
    }

    private static String muted(String content) {
        return "<p style=\"margin:16px 0 0;font-family:Arial,Helvetica,sans-serif;"
            + "font-size:13px;color:" + COLOR_MUTED + ";line-height:1.5\">"
            + content + "</p>";
    }

    private static String cta(String label, String url) {
        return "<table cellpadding=\"0\" cellspacing=\"0\" style=\"margin:24px 0\">"
            + "<tr><td><a href=\"" + url + "\" style=\"" + STYLE_BTN + "\">"
            + label + "</a></td></tr></table>";
    }

    private static String ctaDanger(String label, String url) {
        return "<table cellpadding=\"0\" cellspacing=\"0\" style=\"margin:24px 0\">"
            + "<tr><td><a href=\"" + url + "\" style=\"" + STYLE_BTN_DANGER + "\">"
            + label + "</a></td></tr></table>";
    }

    private static String warning(String message) {
        return "<div style=\"background:" + COLOR_WARNING_BG
            + ";border:1px solid " + COLOR_WARNING_BORDER
            + ";border-radius:6px;padding:12px 16px;margin:0 0 20px\">"
            + "<p style=\"margin:0;font-family:Arial,Helvetica,sans-serif;font-size:14px;"
            + "font-weight:600;color:#92400e\">"
            + escape(message) + "</p></div>";
    }

    private static String infoBox(String content) {
        return "<div style=\"background:#f8fafc;border-left:4px solid " + COLOR_PRIMARY
            + ";border-radius:4px;padding:16px 20px;margin:16px 0\">"
            + "<p style=\"margin:0;font-family:Arial,Helvetica,sans-serif;font-size:14px;"
            + "color:" + COLOR_TEXT + "\">"
            + content + "</p></div>";
    }

    private static String featureList(String... items) {
        StringBuilder sb = new StringBuilder(
            "<ul style=\"margin:0 0 16px;padding-left:20px;font-family:Arial,Helvetica,sans-serif;"
            + "font-size:15px;color:" + COLOR_TEXT + ";line-height:2\">"
        );
        for (String item : items) {
            sb.append("<li>").append(escape(item)).append("</li>");
        }
        sb.append("</ul>");
        return sb.toString();
    }

    private static String featureCard(String title, String description) {
        return "<table width=\"100%\" cellpadding=\"0\" cellspacing=\"0\""
            + " style=\"margin-bottom:8px;border:1px solid " + COLOR_BORDER
            + ";border-radius:6px\"><tr>"
            + "<td style=\"padding:14px 16px;font-family:Arial,Helvetica,sans-serif\">"
            + "<strong style=\"font-size:14px;color:" + COLOR_TEXT + "\">" + title + "</strong>"
            + "<br><span style=\"font-size:13px;color:" + COLOR_MUTED + "\">"
            + escape(description) + "</span>"
            + "</td></tr></table>";
    }

    private static String escape(String input) {
        if (input == null) {
            return "";
        }
        return input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;");
    }
}
