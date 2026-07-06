package com.taskflowpro.user.presentation;

import com.taskflowpro.shared.response.ApiResponse;
import com.taskflowpro.user.application.dto.response.UserDataExportResponse;
import com.taskflowpro.user.application.service.UserPrivacyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserPrivacyController")
class UserPrivacyControllerTest {

    @Mock
    private UserPrivacyService userPrivacyService;

    private UserPrivacyController controller;

    @BeforeEach
    void setUp() {
        controller = new UserPrivacyController(userPrivacyService);
    }

    @Nested
    @DisplayName("exportarDadosPessoais")
    class ExportarDadosPessoais {

        @Test
        @DisplayName("delega exportação de dados para o serviço de privacidade")
        void deveDelegarExportacaoParaOServico() {
            UUID userId = UUID.randomUUID();
            UserDataExportResponse.PerfilData perfil = new UserDataExportResponse.PerfilData(
                userId, "user@test.com", "Ana", "Silva", null, Instant.now(), null);
            UserDataExportResponse resposta = new UserDataExportResponse(perfil, List.of(), Instant.now());
            when(userPrivacyService.exportarDadosPessoais(userId)).thenReturn(resposta);

            ResponseEntity<ApiResponse<UserDataExportResponse>> response =
                controller.exportarDadosPessoais(userId.toString());

            assertThat(response.getBody().getData()).isEqualTo(resposta);
        }
    }

    @Nested
    @DisplayName("anonimizarConta")
    class AnonimizarConta {

        @Test
        @DisplayName("delega anonimização de conta para o serviço de privacidade")
        void deveDelegarAnonimizacaoParaOServico() {
            UUID userId = UUID.randomUUID();

            ResponseEntity<ApiResponse<Void>> response = controller.anonimizarConta(userId.toString());

            verify(userPrivacyService).anonimizarConta(userId);
            assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        }
    }
}
