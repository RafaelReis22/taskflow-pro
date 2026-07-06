package com.taskflowpro.user.presentation;

import com.taskflowpro.shared.response.ApiResponse;
import com.taskflowpro.user.application.dto.request.ChangePasswordRequest;
import com.taskflowpro.user.application.dto.request.UpdateProfileRequest;
import com.taskflowpro.user.application.dto.response.UserProfileResponse;
import com.taskflowpro.user.application.service.UserProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserProfileController")
class UserProfileControllerTest {

    @Mock
    private UserProfileService userProfileService;

    private UserProfileController controller;

    @BeforeEach
    void setUp() {
        controller = new UserProfileController(userProfileService);
    }

    @Nested
    @DisplayName("getProfile")
    class GetProfile {

        @Test
        @DisplayName("retorna o perfil do usuário autenticado a partir do principal")
        void deveRetornarPerfilDoUsuarioAutenticado() {
            UUID userId = UUID.randomUUID();
            UserProfileResponse resposta = new UserProfileResponse(
                userId, "user@test.com", "Ana", "Silva", null, false, Instant.now(), "USER");
            when(userProfileService.getProfile(userId)).thenReturn(resposta);

            ResponseEntity<ApiResponse<UserProfileResponse>> response =
                controller.getProfile(userId.toString());

            assertThat(response.getBody().getData()).isEqualTo(resposta);
        }
    }

    @Nested
    @DisplayName("updateProfile")
    class UpdateProfile {

        @Test
        @DisplayName("delega atualização de perfil para o serviço")
        void deveDelegarAtualizacaoParaOServico() {
            UUID userId = UUID.randomUUID();
            UpdateProfileRequest request = new UpdateProfileRequest("Bruno", "Costa");
            UserProfileResponse resposta = new UserProfileResponse(
                userId, "user@test.com", "Bruno", "Costa", null, false, Instant.now(), "USER");
            when(userProfileService.updateProfile(userId, request)).thenReturn(resposta);

            ResponseEntity<ApiResponse<UserProfileResponse>> response =
                controller.updateProfile(userId.toString(), request);

            assertThat(response.getBody().getData().firstName()).isEqualTo("Bruno");
        }
    }

    @Nested
    @DisplayName("uploadAvatar")
    class UploadAvatar {

        @Test
        @DisplayName("delega upload de avatar para o serviço")
        void deveDelegarUploadParaOServico() {
            UUID userId = UUID.randomUUID();
            MockMultipartFile file = new MockMultipartFile("file", "foto.png", "image/png", "x".getBytes());
            UserProfileResponse resposta = new UserProfileResponse(
                userId, "user@test.com", "Ana", "Silva", "avatars/foto.png", false, Instant.now(), "USER");
            when(userProfileService.updateAvatar(eq(userId), any())).thenReturn(resposta);

            ResponseEntity<ApiResponse<UserProfileResponse>> response =
                controller.uploadAvatar(userId.toString(), file);

            assertThat(response.getBody().getData().avatarUrl()).isEqualTo("avatars/foto.png");
        }
    }

    @Nested
    @DisplayName("changePassword")
    class ChangePassword {

        @Test
        @DisplayName("delega alteração de senha e retorna mensagem de sucesso")
        void deveDelegarAlteracaoDeSenha() {
            UUID userId = UUID.randomUUID();
            ChangePasswordRequest request = new ChangePasswordRequest("antiga", "nova");

            ResponseEntity<ApiResponse<Void>> response = controller.changePassword(userId.toString(), request);

            verify(userProfileService).changePassword(userId, request);
            assertThat(response.getBody().getMessage()).isEqualTo("Senha alterada com sucesso");
        }
    }
}
