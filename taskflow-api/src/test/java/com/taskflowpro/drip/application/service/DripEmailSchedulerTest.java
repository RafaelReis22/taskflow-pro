package com.taskflowpro.drip.application.service;

import com.taskflowpro.drip.application.port.out.DripEmailLogRepositoryPort;
import com.taskflowpro.drip.domain.entity.DripEmailLog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("DripEmailScheduler")
class DripEmailSchedulerTest {

    @Mock
    private DripEmailLogRepositoryPort logRepository;

    @Mock
    private DripEmailSender emailSender;

    @Mock
    private JdbcTemplate jdbcTemplate;

    private DripEmailScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = new DripEmailScheduler(logRepository, emailSender, jdbcTemplate);
    }

    private void stubUsuariosPorTipo(Map<String, List<Map<String, Object>>> usuariosPorTipo) {
        when(jdbcTemplate.queryForList(anyString(), any(Instant.class), any(Instant.class), anyString()))
            .thenAnswer(invocation -> {
                String emailType = invocation.getArgument(3, String.class);
                return usuariosPorTipo.getOrDefault(emailType, List.of());
            });
    }

    @Test
    @DisplayName("envia e-mail de dia 3 para usuário elegível e registra o log")
    void enviaEmailDia3ParaUsuarioElegivel() {
        UUID userId = UUID.randomUUID();
        Map<String, Object> user = Map.of("id", userId, "email", "novo@test.com", "first_name", "Ana");
        stubUsuariosPorTipo(Map.of("ONBOARDING_DAY3", List.of(user)));

        scheduler.enviarDripEmails();

        verify(emailSender).sendDay3TipsEmail("novo@test.com", "Ana");
        verify(logRepository).save(argThat((DripEmailLog l) ->
            l.getUserId().equals(userId) && "ONBOARDING_DAY3".equals(l.getEmailType())));
    }

    @Test
    @DisplayName("envia e-mail de dia 7 para usuário elegível")
    void enviaEmailDia7ParaUsuarioElegivel() {
        Map<String, Object> user = Map.of("id", UUID.randomUUID(), "email", "b@test.com", "first_name", "Bia");
        stubUsuariosPorTipo(Map.of("ONBOARDING_DAY7", List.of(user)));

        scheduler.enviarDripEmails();

        verify(emailSender).sendDay7FeatureEmail("b@test.com", "Bia");
    }

    @Test
    @DisplayName("envia e-mail de dia 12 para usuário elegível")
    void enviaEmailDia12ParaUsuarioElegivel() {
        Map<String, Object> user = Map.of("id", UUID.randomUUID(), "email", "c@test.com", "first_name", "Caio");
        stubUsuariosPorTipo(Map.of("ONBOARDING_DAY12", List.of(user)));

        scheduler.enviarDripEmails();

        verify(emailSender).sendDay12TrialEndingEmail("c@test.com", "Caio");
    }

    @Test
    @DisplayName("não interrompe o ciclo quando processar um usuário falha")
    void naoInterrompeOCicloQuandoUmUsuarioFalha() {
        UUID okUserId = UUID.randomUUID();
        Map<String, Object> userComFalha = Map.of("id", UUID.randomUUID(), "email", "falha@test.com");
        Map<String, Object> userOk = Map.of("id", okUserId, "email", "ok@test.com", "first_name", "Ok");
        stubUsuariosPorTipo(Map.of("ONBOARDING_DAY3", List.of(userComFalha, userOk)));
        doThrow(new RuntimeException("log indisponível"))
            .when(logRepository).save(argThat((DripEmailLog l) -> !okUserId.equals(l.getUserId())));

        scheduler.enviarDripEmails();

        verify(emailSender).sendDay3TipsEmail("ok@test.com", "Ok");
        verify(logRepository).save(argThat((DripEmailLog l) -> okUserId.equals(l.getUserId())));
    }

    @Test
    @DisplayName("não envia nada quando não há usuários elegíveis em nenhuma janela")
    void naoEnviaNadaQuandoNaoHaUsuariosElegiveis() {
        stubUsuariosPorTipo(Map.of());

        scheduler.enviarDripEmails();

        verifyNoInteractions(emailSender);
        verifyNoInteractions(logRepository);
    }
}
