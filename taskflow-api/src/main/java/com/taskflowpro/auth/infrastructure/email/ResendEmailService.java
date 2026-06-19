package com.taskflowpro.auth.infrastructure.email;

import com.resend.Resend;
import com.resend.core.exception.ResendException;
import com.resend.services.emails.model.CreateEmailOptions;
import com.taskflowpro.auth.application.port.out.EmailServicePort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import org.springframework.context.annotation.Primary;

@Slf4j
@Service
@Primary
@ConditionalOnProperty(name = "resend.api-key")
public class ResendEmailService implements EmailServicePort {

    private final Resend resend;
    private final String fromEmail;
    private final String frontendUrl;

    public ResendEmailService(
            @Value("${resend.api-key}") String apiKey,
            @Value("${resend.from-email:noreply@taskflowpro.com}") String fromEmail,
            @Value("${app.frontend-url:https://taskflowpro.com}") String frontendUrl) {
        this.resend = new Resend(apiKey);
        this.fromEmail = fromEmail;
        this.frontendUrl = frontendUrl;
    }

    @Async
    @Override
    public void sendEmailVerification(String toEmail, String firstName, String verificationToken) {
        String verificationUrl = frontendUrl + "/auth/verify-email?token=" + verificationToken;
        enviar(toEmail, "Confirme seu e-mail — TaskFlow Pro",
                buildVerificationEmail(firstName, verificationUrl));
    }

    @Async
    @Override
    public void sendPasswordReset(String toEmail, String firstName, String resetToken) {
        String resetUrl = frontendUrl + "/auth/reset-password?token=" + resetToken;
        enviar(toEmail, "Redefinição de senha — TaskFlow Pro",
                buildPasswordResetEmail(firstName, resetUrl));
    }

    private void enviar(String to, String subject, String html) {
        try {
            resend.emails().send(CreateEmailOptions.builder()
                    .from(fromEmail)
                    .to(to)
                    .subject(subject)
                    .html(html)
                    .build());
            log.debug("E-mail Resend enviado para: {}", to);
        } catch (ResendException e) {
            log.error("Falha ao enviar e-mail Resend para {}: {}", to, e.getMessage());
            throw new RuntimeException("Falha ao enviar e-mail", e);
        }
    }

    private String buildVerificationEmail(String firstName, String verificationUrl) {
        return """
            <!DOCTYPE html>
            <html lang="pt-BR">
            <head><meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <title>Confirme seu e-mail</title>
            </head>
            <body style="margin:0;padding:0;background:#f8fafc;font-family:'Inter',system-ui,sans-serif">
              <table width="100%%" cellpadding="0" cellspacing="0" style="padding:48px 16px">
                <tr><td align="center">
                  <table width="560" cellpadding="0" cellspacing="0"
                         style="background:#fff;border-radius:12px;border:1px solid #e2e8f0;overflow:hidden">
                    <tr>
                      <td style="background:#6366f1;padding:32px 40px">
                        <h1 style="margin:0;color:#fff;font-size:20px;font-weight:700">TaskFlow Pro</h1>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:40px">
                        <h2 style="margin:0 0 16px;color:#1e293b;font-size:22px">
                          Olá, %s! 👋
                        </h2>
                        <p style="margin:0 0 24px;color:#475569;line-height:1.6">
                          Obrigado por se cadastrar no <strong>TaskFlow Pro</strong>.
                          Clique no botão abaixo para confirmar seu e-mail e ativar sua conta.
                        </p>
                        <table cellpadding="0" cellspacing="0">
                          <tr>
                            <td style="border-radius:8px;background:#6366f1">
                              <a href="%s"
                                 style="display:inline-block;padding:14px 28px;color:#fff;
                                        font-weight:600;font-size:15px;text-decoration:none">
                                Confirmar e-mail
                              </a>
                            </td>
                          </tr>
                        </table>
                        <p style="margin:32px 0 0;color:#94a3b8;font-size:13px;line-height:1.5">
                          O link expira em 24 horas. Se você não criou uma conta no TaskFlow Pro,
                          ignore este e-mail.
                        </p>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:20px 40px;border-top:1px solid #f1f5f9">
                        <p style="margin:0;color:#94a3b8;font-size:12px">
                          © 2026 TaskFlow Pro. Todos os direitos reservados.
                        </p>
                      </td>
                    </tr>
                  </table>
                </td></tr>
              </table>
            </body>
            </html>
            """.formatted(firstName, verificationUrl);
    }

    @Async
    @Override
    public void sendWelcome(String toEmail, String firstName) {
        String html = """
            <!DOCTYPE html>
            <html lang="pt-BR">
            <head><meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <title>Bem-vindo ao TaskFlow Pro</title>
            </head>
            <body style="margin:0;padding:0;background:#f8fafc;font-family:'Inter',system-ui,sans-serif">
              <table width="100%%" cellpadding="0" cellspacing="0" style="padding:48px 16px">
                <tr><td align="center">
                  <table width="560" cellpadding="0" cellspacing="0"
                         style="background:#fff;border-radius:12px;box-shadow:0 1px 3px rgba(0,0,0,.08)">
                    <tr>
                      <td style="padding:40px 40px 32px;border-bottom:1px solid #f1f5f9">
                        <span style="font-size:22px;font-weight:700;color:#0f172a">TaskFlow Pro</span>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:40px 40px 32px">
                        <h1 style="margin:0 0 16px;font-size:24px;color:#0f172a">
                          Bem-vindo, %s!
                        </h1>
                        <p style="margin:0 0 32px;color:#475569;font-size:15px;line-height:1.6">
                          Sua conta está ativa. Crie sua primeira organização,
                          convide a equipe e comece a gerenciar projetos.
                        </p>
                        <table cellpadding="0" cellspacing="0">
                          <tr>
                            <td style="border-radius:8px;background:#6366f1">
                              <a href="%s/onboarding"
                                 style="display:inline-block;padding:14px 28px;color:#fff;
                                        font-weight:600;font-size:15px;text-decoration:none">
                                Começar agora
                              </a>
                            </td>
                          </tr>
                        </table>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:20px 40px;border-top:1px solid #f1f5f9">
                        <p style="margin:0;color:#94a3b8;font-size:12px">
                          © 2026 TaskFlow Pro. Todos os direitos reservados.
                        </p>
                      </td>
                    </tr>
                  </table>
                </td></tr>
              </table>
            </body>
            </html>
            """.formatted(firstName, frontendUrl);
        enviar(toEmail, "Bem-vindo ao TaskFlow Pro!", html);
    }

    @Async
    @Override
    public void sendInvitation(String toEmail, String organizationName, String inviteLink) {
        enviar(toEmail, "Você foi convidado para " + organizationName + " — TaskFlow Pro",
                buildInvitationEmail(organizationName, inviteLink));
    }

    private String buildInvitationEmail(String organizationName, String inviteLink) {
        return """
            <!DOCTYPE html>
            <html lang="pt-BR">
            <head><meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <title>Convite TaskFlow Pro</title>
            </head>
            <body style="margin:0;padding:0;background:#f8fafc;font-family:'Inter',system-ui,sans-serif">
              <table width="100%%" cellpadding="0" cellspacing="0" style="padding:48px 16px">
                <tr><td align="center">
                  <table width="560" cellpadding="0" cellspacing="0"
                         style="background:#fff;border-radius:12px;border:1px solid #e2e8f0;overflow:hidden">
                    <tr>
                      <td style="background:#6366f1;padding:32px 40px">
                        <h1 style="margin:0;color:#fff;font-size:20px;font-weight:700">TaskFlow Pro</h1>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:40px">
                        <h2 style="margin:0 0 16px;color:#1e293b;font-size:22px">
                          Você foi convidado! 🎉
                        </h2>
                        <p style="margin:0 0 8px;color:#475569;line-height:1.6">
                          Você recebeu um convite para entrar na organização
                          <strong>%s</strong> no TaskFlow Pro.
                        </p>
                        <p style="margin:0 0 24px;color:#475569;line-height:1.6">
                          Clique no botão abaixo para aceitar o convite e começar a colaborar.
                        </p>
                        <table cellpadding="0" cellspacing="0">
                          <tr>
                            <td style="border-radius:8px;background:#6366f1">
                              <a href="%s"
                                 style="display:inline-block;padding:14px 28px;color:#fff;
                                        font-weight:600;font-size:15px;text-decoration:none">
                                Aceitar convite
                              </a>
                            </td>
                          </tr>
                        </table>
                        <p style="margin:32px 0 0;color:#94a3b8;font-size:13px;line-height:1.5">
                          O convite expira em 7 dias. Se você não esperava este convite,
                          pode ignorar este e-mail com segurança.
                        </p>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:20px 40px;border-top:1px solid #f1f5f9">
                        <p style="margin:0;color:#94a3b8;font-size:12px">
                          © 2026 TaskFlow Pro. Todos os direitos reservados.
                        </p>
                      </td>
                    </tr>
                  </table>
                </td></tr>
              </table>
            </body>
            </html>
            """.formatted(organizationName, inviteLink);
    }

    private String buildPasswordResetEmail(String firstName, String resetUrl) {
        return """
            <!DOCTYPE html>
            <html lang="pt-BR">
            <head><meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <title>Redefinição de senha</title>
            </head>
            <body style="margin:0;padding:0;background:#f8fafc;font-family:'Inter',system-ui,sans-serif">
              <table width="100%%" cellpadding="0" cellspacing="0" style="padding:48px 16px">
                <tr><td align="center">
                  <table width="560" cellpadding="0" cellspacing="0"
                         style="background:#fff;border-radius:12px;border:1px solid #e2e8f0;overflow:hidden">
                    <tr>
                      <td style="background:#6366f1;padding:32px 40px">
                        <h1 style="margin:0;color:#fff;font-size:20px;font-weight:700">TaskFlow Pro</h1>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:40px">
                        <h2 style="margin:0 0 16px;color:#1e293b;font-size:22px">
                          Redefinição de senha
                        </h2>
                        <p style="margin:0 0 8px;color:#475569">Olá, %s!</p>
                        <p style="margin:0 0 24px;color:#475569;line-height:1.6">
                          Recebemos uma solicitação para redefinir a senha da sua conta.
                          Clique no botão abaixo para criar uma nova senha.
                        </p>
                        <table cellpadding="0" cellspacing="0">
                          <tr>
                            <td style="border-radius:8px;background:#6366f1">
                              <a href="%s"
                                 style="display:inline-block;padding:14px 28px;color:#fff;
                                        font-weight:600;font-size:15px;text-decoration:none">
                                Redefinir senha
                              </a>
                            </td>
                          </tr>
                        </table>
                        <p style="margin:32px 0 0;color:#94a3b8;font-size:13px;line-height:1.5">
                          O link expira em 1 hora. Se você não solicitou a redefinição,
                          ignore este e-mail — sua senha permanecerá inalterada.
                        </p>
                      </td>
                    </tr>
                    <tr>
                      <td style="padding:20px 40px;border-top:1px solid #f1f5f9">
                        <p style="margin:0;color:#94a3b8;font-size:12px">
                          © 2026 TaskFlow Pro. Todos os direitos reservados.
                        </p>
                      </td>
                    </tr>
                  </table>
                </td></tr>
              </table>
            </body>
            </html>
            """.formatted(firstName, resetUrl);
    }

    @Async
    @Override
    public void sendTrialWillEnd(String toEmail, String firstName, int daysLeft, String billingUrl) {
        String subject = "Seu trial do TaskFlow Pro expira em " + daysLeft + " dia(s)";
        String html = """
            <!DOCTYPE html><html lang="pt-BR"><head><meta charset="UTF-8"></head>
            <body style="margin:0;padding:0;background:#f8fafc;font-family:'Inter',system-ui,sans-serif">
              <table width="100%%" cellpadding="0" cellspacing="0" style="padding:48px 16px">
                <tr><td align="center">
                  <table width="560" cellpadding="0" cellspacing="0"
                         style="background:#fff;border-radius:12px;border:1px solid #e2e8f0;overflow:hidden">
                    <tr><td style="background:#f59e0b;padding:32px 40px">
                      <h1 style="margin:0;color:#fff;font-size:20px;font-weight:700">⏰ TaskFlow Pro</h1>
                    </td></tr>
                    <tr><td style="padding:40px">
                      <h2 style="margin:0 0 16px;color:#1e293b;font-size:22px">Olá, %s!</h2>
                      <p style="margin:0 0 16px;color:#475569">
                        Seu período de trial expira em <strong>%d dia(s)</strong>.</p>
                      <p style="margin:0 0 24px;color:#475569">
                        Assine agora para continuar com acesso completo.</p>
                      <table cellpadding="0" cellspacing="0"><tr>
                        <td style="border-radius:8px;background:#6366f1">
                          <a href="%s" style="display:inline-block;padding:14px 28px;color:#fff;font-weight:600;font-size:15px;text-decoration:none">
                            Assinar agora →
                          </a>
                        </td>
                      </tr></table>
                      <p style="margin:24px 0 0;color:#94a3b8;font-size:13px">
                        Após o trial, você continua no plano Gratuito.</p>
                    </td></tr>
                    <tr><td style="padding:20px 40px;border-top:1px solid #f1f5f9">
                      <p style="margin:0;color:#94a3b8;font-size:12px">© 2026 TaskFlow Pro.</p>
                    </td></tr>
                  </table>
                </td></tr>
              </table>
            </body></html>
            """.formatted(firstName, daysLeft, billingUrl);
        enviar(toEmail, subject, html);
    }

    @Async
    @Override
    public void sendPaymentFailed(String toEmail, String firstName, String updatePaymentUrl) {
        String html = """
            <!DOCTYPE html><html lang="pt-BR"><head><meta charset="UTF-8"></head>
            <body style="margin:0;padding:0;background:#f8fafc;font-family:'Inter',system-ui,sans-serif">
              <table width="100%%" cellpadding="0" cellspacing="0" style="padding:48px 16px">
                <tr><td align="center">
                  <table width="560" cellpadding="0" cellspacing="0"
                         style="background:#fff;border-radius:12px;border:1px solid #e2e8f0;overflow:hidden">
                    <tr><td style="background:#dc2626;padding:32px 40px">
                      <h1 style="margin:0;color:#fff;font-size:20px;font-weight:700">⚠️ TaskFlow Pro</h1>
                    </td></tr>
                    <tr><td style="padding:40px">
                      <h2 style="margin:0 0 16px;color:#1e293b;font-size:22px">Pagamento falhou, %s</h2>
                      <p style="margin:0 0 16px;color:#475569">
                        Não conseguimos processar o pagamento da sua assinatura.</p>
                      <p style="margin:0 0 24px;color:#475569">Atualize seu cartão para manter o acesso completo.</p>
                      <table cellpadding="0" cellspacing="0"><tr>
                        <td style="border-radius:8px;background:#dc2626">
                          <a href="%s" style="display:inline-block;padding:14px 28px;color:#fff;font-weight:600;font-size:15px;text-decoration:none">
                            Atualizar pagamento →
                          </a>
                        </td>
                      </tr></table>
                    </td></tr>
                    <tr><td style="padding:20px 40px;border-top:1px solid #f1f5f9">
                      <p style="margin:0;color:#94a3b8;font-size:12px">© 2026 TaskFlow Pro.</p>
                    </td></tr>
                  </table>
                </td></tr>
              </table>
            </body></html>
            """.formatted(firstName, updatePaymentUrl);
        enviar(toEmail, "Ação necessária — pagamento falhou no TaskFlow Pro", html);
    }

    @Async
    @Override
    public void sendSubscriptionCanceled(String toEmail, String firstName, String orgName) {
        String html = """
            <!DOCTYPE html><html lang="pt-BR"><head><meta charset="UTF-8"></head>
            <body style="margin:0;padding:0;background:#f8fafc;font-family:'Inter',system-ui,sans-serif">
              <table width="100%%" cellpadding="0" cellspacing="0" style="padding:48px 16px">
                <tr><td align="center">
                  <table width="560" cellpadding="0" cellspacing="0"
                         style="background:#fff;border-radius:12px;border:1px solid #e2e8f0;overflow:hidden">
                    <tr><td style="background:#6366f1;padding:32px 40px">
                      <h1 style="margin:0;color:#fff;font-size:20px;font-weight:700">TaskFlow Pro</h1>
                    </td></tr>
                    <tr><td style="padding:40px">
                      <h2 style="margin:0 0 16px;color:#1e293b;font-size:22px">Assinatura cancelada</h2>
                      <p style="margin:0 0 16px;color:#475569">Olá, <strong>%s</strong>.</p>
                      <p style="margin:0 0 24px;color:#475569">
                        A assinatura da organização <strong>%s</strong> foi cancelada.
                        Sua conta foi movida para o plano Gratuito.</p>
                      <table cellpadding="0" cellspacing="0"><tr>
                        <td style="border-radius:8px;background:#6366f1">
                          <a href="%s/dashboard/billing" style="display:inline-block;padding:14px 28px;color:#fff;font-weight:600;font-size:15px;text-decoration:none">
                            Reativar assinatura →
                          </a>
                        </td>
                      </tr></table>
                    </td></tr>
                    <tr><td style="padding:20px 40px;border-top:1px solid #f1f5f9">
                      <p style="margin:0;color:#94a3b8;font-size:12px">© 2026 TaskFlow Pro.</p>
                    </td></tr>
                  </table>
                </td></tr>
              </table>
            </body></html>
            """.formatted(firstName, orgName, frontendUrl);
        enviar(toEmail, "Assinatura cancelada — TaskFlow Pro", html);
    }

    @Async
    @Override
    public void sendSubscriptionActivated(String toEmail, String firstName, String planName) {
        String html = """
            <!DOCTYPE html><html lang="pt-BR"><head><meta charset="UTF-8"></head>
            <body style="margin:0;padding:0;background:#f8fafc;font-family:'Inter',system-ui,sans-serif">
              <table width="100%%" cellpadding="0" cellspacing="0" style="padding:48px 16px">
                <tr><td align="center">
                  <table width="560" cellpadding="0" cellspacing="0"
                         style="background:#fff;border-radius:12px;border:1px solid #e2e8f0;overflow:hidden">
                    <tr><td style="background:#6366f1;padding:32px 40px">
                      <h1 style="margin:0;color:#fff;font-size:20px;font-weight:700">✅ TaskFlow Pro</h1>
                    </td></tr>
                    <tr><td style="padding:40px">
                      <h2 style="margin:0 0 16px;color:#1e293b;font-size:22px">Bem-vindo ao plano %s, %s!</h2>
                      <p style="margin:0 0 24px;color:#475569">
                        Sua assinatura está ativa. Aproveite todos os recursos.</p>
                      <table cellpadding="0" cellspacing="0"><tr>
                        <td style="border-radius:8px;background:#6366f1">
                          <a href="%s/dashboard" style="display:inline-block;padding:14px 28px;color:#fff;font-weight:600;font-size:15px;text-decoration:none">
                            Acessar dashboard →
                          </a>
                        </td>
                      </tr></table>
                    </td></tr>
                    <tr><td style="padding:20px 40px;border-top:1px solid #f1f5f9">
                      <p style="margin:0;color:#94a3b8;font-size:12px">© 2026 TaskFlow Pro.</p>
                    </td></tr>
                  </table>
                </td></tr>
              </table>
            </body></html>
            """.formatted(planName, firstName, frontendUrl);
        enviar(toEmail, "Plano " + planName + " ativado — TaskFlow Pro", html);
    }

    @Async
    @Override
    public void sendTaskAssigned(String toEmail, String firstName, String taskTitle,
                                 String projectName, String taskUrl) {
        String html = """
            <!DOCTYPE html><html lang="pt-BR"><head><meta charset="UTF-8"></head>
            <body style="font-family:sans-serif;max-width:600px;margin:0 auto;padding:24px">
              <h1 style="color:#1e293b">Olá, %s!</h1>
              <p>A tarefa <strong>"%s"</strong> foi atribuída a você no projeto <strong>%s</strong>.</p>
              <a href="%s" style="display:inline-block;padding:12px 24px;background:#6366f1;color:#fff;text-decoration:none;border-radius:6px;font-weight:600">Ver tarefa</a>
            </body></html>
            """.formatted(firstName, taskTitle, projectName, taskUrl);
        enviar(toEmail, "Tarefa atribuída: " + taskTitle, html);
    }

    @Async
    @Override
    public void sendDueDateReminder(String toEmail, String firstName, String taskTitle,
                                    java.time.LocalDate dueDate, String taskUrl) {
        String html = """
            <!DOCTYPE html><html lang="pt-BR"><head><meta charset="UTF-8"></head>
            <body style="font-family:sans-serif;max-width:600px;margin:0 auto;padding:24px">
              <h1 style="color:#dc2626">Olá, %s — tarefa vencendo amanhã!</h1>
              <p>A tarefa <strong>"%s"</strong> vence em <strong>%s</strong>.</p>
              <a href="%s" style="display:inline-block;padding:12px 24px;background:#dc2626;color:#fff;text-decoration:none;border-radius:6px;font-weight:600">Ver tarefa</a>
            </body></html>
            """.formatted(firstName, taskTitle, dueDate.toString(), taskUrl);
        enviar(toEmail, "Lembrete: \"" + taskTitle + "\" vence amanhã", html);
    }
}
