package com.taskflowpro.drip.application.service;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Properties;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("DripEmailSender")
class DripEmailSenderTest {

    @Mock
    private JavaMailSender mailSender;

    private DripEmailSender dripEmailSender;

    @BeforeEach
    void setUp() {
        dripEmailSender = new DripEmailSender(mailSender);
        ReflectionTestUtils.setField(dripEmailSender, "fromEmail", "noreply@taskflowpro.com");
        ReflectionTestUtils.setField(dripEmailSender, "frontendUrl", "http://localhost:3000");
        lenient().when(mailSender.createMimeMessage())
            .thenReturn(new MimeMessage(Session.getDefaultInstance(new Properties())));
    }

    @Test
    @DisplayName("sendDay3TipsEmail envia e-mail com link de convite")
    void sendDay3TipsEmailEnviaEmail() {
        dripEmailSender.sendDay3TipsEmail("user@test.com", "Ana");

        verify(mailSender).send(any(MimeMessage.class));
    }

    @Test
    @DisplayName("sendDay7FeatureEmail envia e-mail")
    void sendDay7FeatureEmailEnviaEmail() {
        dripEmailSender.sendDay7FeatureEmail("user@test.com", "Ana");

        verify(mailSender).send(any(MimeMessage.class));
    }

    @Test
    @DisplayName("sendDay12TrialEndingEmail envia e-mail")
    void sendDay12TrialEndingEmailEnviaEmail() {
        dripEmailSender.sendDay12TrialEndingEmail("user@test.com", "Ana");

        verify(mailSender).send(any(MimeMessage.class));
    }

    @Test
    @DisplayName("sendTaskAssigned envia e-mail")
    void sendTaskAssignedEnviaEmail() {
        dripEmailSender.sendTaskAssigned("user@test.com", "Ana", "Corrigir bug", "Projeto X",
            "http://localhost:3000/dashboard/projects/1");

        verify(mailSender).send(any(MimeMessage.class));
    }

    @Test
    @DisplayName("sendDueDateReminder envia e-mail")
    void sendDueDateReminderEnviaEmail() {
        dripEmailSender.sendDueDateReminder("user@test.com", "Ana", "Corrigir bug", "2026-01-01",
            "http://localhost:3000/dashboard/projects/1");

        verify(mailSender).send(any(MimeMessage.class));
    }
}
