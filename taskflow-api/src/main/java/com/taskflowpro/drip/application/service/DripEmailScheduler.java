package com.taskflowpro.drip.application.service;

import com.taskflowpro.drip.domain.entity.DripEmailLog;
import com.taskflowpro.drip.infrastructure.persistence.DripEmailLogJpaRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DripEmailScheduler {

    private static final String TYPE_DAY3 = "ONBOARDING_DAY3";
    private static final String TYPE_DAY7 = "ONBOARDING_DAY7";
    private static final String TYPE_DAY12 = "ONBOARDING_DAY12";
    private static final int DAYS_WINDOW = 1;

    private final DripEmailLogJpaRepository logRepository;
    private final DripEmailSender emailSender;
    private final JdbcTemplate jdbcTemplate;

    @Scheduled(cron = "0 0 9 * * *")
    public void enviarDripEmails() {
        log.info("Iniciando ciclo de drip emails");
        enviarEmailsPorDia(3, TYPE_DAY3);
        enviarEmailsPorDia(7, TYPE_DAY7);
        enviarEmailsPorDia(12, TYPE_DAY12);
    }

    private void enviarEmailsPorDia(int diasAposCriacao, String emailType) {
        Instant from = Instant.now().minus(diasAposCriacao + DAYS_WINDOW, ChronoUnit.DAYS);
        Instant to = Instant.now().minus(diasAposCriacao, ChronoUnit.DAYS);

        List<Map<String, Object>> users = jdbcTemplate.queryForList(
            """
            SELECT u.id, u.email, u.first_name
            FROM users u
            WHERE u.created_at BETWEEN ? AND ?
              AND u.email_verified_at IS NOT NULL
              AND NOT EXISTS (
                SELECT 1 FROM drip_email_log d
                WHERE d.user_id = u.id AND d.email_type = ?
              )
            """,
            from, to, emailType
        );

        log.info("Drip {} — {} usuarios elegiveis", emailType, users.size());

        for (Map<String, Object> user : users) {
            processarUsuario(user, emailType);
        }
    }

    private void processarUsuario(Map<String, Object> user, String emailType) {
        try {
            UUID userId = (UUID) user.get("id");
            String email = (String) user.get("email");
            String firstName = (String) user.get("first_name");

            switch (emailType) {
                case TYPE_DAY3 -> emailSender.sendDay3TipsEmail(email, firstName);
                case TYPE_DAY7 -> emailSender.sendDay7FeatureEmail(email, firstName);
                case TYPE_DAY12 -> emailSender.sendDay12TrialEndingEmail(email, firstName);
                default -> log.warn("Tipo de drip email desconhecido: {}", emailType);
            }

            logRepository.save(DripEmailLog.builder()
                .userId(userId)
                .emailType(emailType)
                .sentAt(Instant.now())
                .build());

        } catch (Exception ex) {
            log.error("Erro ao enviar drip {} para {}: {}", emailType, user.get("email"), ex.getMessage());
        }
    }
}
