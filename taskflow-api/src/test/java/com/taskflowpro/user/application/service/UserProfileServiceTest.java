package com.taskflowpro.user.application.service;

import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.shared.exception.ResourceNotFoundException;
import com.taskflowpro.user.application.dto.request.ChangePasswordRequest;
import com.taskflowpro.user.application.dto.request.UpdateProfileRequest;
import com.taskflowpro.user.application.dto.response.UserProfileResponse;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserProfileService")
class UserProfileServiceTest {

    @Mock
    private UserRepositoryPort userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserProfileService userProfileService;

    @Nested
    @DisplayName("getProfile")
    class GetProfile {

        @Test
        @DisplayName("deve retornar perfil do usuário")
        void deveRetornarPerfil() {
            UUID userId = UUID.randomUUID();
            User user = User.builder()
                .id(userId)
                .email("user@test.com")
                .firstName("João")
                .lastName("Silva")
                .createdAt(Instant.now())
                .build();

            when(userRepository.findById(userId)).thenReturn(Optional.of(user));

            UserProfileResponse resp = userProfileService.getProfile(userId);

            assertThat(resp.email()).isEqualTo("user@test.com");
            assertThat(resp.firstName()).isEqualTo("João");
        }

        @Test
        @DisplayName("deve lançar exceção para usuário inexistente")
        void deveLancarExcecaoParaUsuarioInexistente() {
            UUID userId = UUID.randomUUID();
            when(userRepository.findById(userId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> userProfileService.getProfile(userId))
                .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("updateProfile")
    class UpdateProfile {

        @Test
        @DisplayName("deve atualizar nome do usuário")
        void deveAtualizarNome() {
            UUID userId = UUID.randomUUID();
            User user = User.builder()
                .id(userId)
                .email("user@test.com")
                .firstName("João")
                .lastName("Silva")
                .createdAt(Instant.now())
                .build();

            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(userRepository.save(any())).thenReturn(user);

            UpdateProfileRequest req = new UpdateProfileRequest("Maria", "Santos");
            UserProfileResponse resp = userProfileService.updateProfile(userId, req);

            assertThat(user.getFirstName()).isEqualTo("Maria");
            assertThat(user.getLastName()).isEqualTo("Santos");
            verify(userRepository).save(user);
        }
    }

    @Nested
    @DisplayName("changePassword")
    class ChangePassword {

        @Test
        @DisplayName("deve alterar senha com sucesso")
        void deveAlterarSenha() {
            UUID userId = UUID.randomUUID();
            User user = User.builder()
                .id(userId)
                .email("user@test.com")
                .passwordHash("$2a$hash")
                .createdAt(Instant.now())
                .build();

            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(passwordEncoder.matches("senhaAtual", "$2a$hash")).thenReturn(true);
            when(passwordEncoder.encode("novaSenha")).thenReturn("$2a$newhash");
            when(userRepository.save(any())).thenReturn(user);

            userProfileService.changePassword(userId,
                new ChangePasswordRequest("senhaAtual", "novaSenha"));

            assertThat(user.getPasswordHash()).isEqualTo("$2a$newhash");
            verify(userRepository).save(user);
        }

        @Test
        @DisplayName("deve rejeitar senha atual incorreta")
        void deveRejeitarSenhaAtualIncorreta() {
            UUID userId = UUID.randomUUID();
            User user = User.builder()
                .id(userId)
                .email("user@test.com")
                .passwordHash("$2a$hash")
                .createdAt(Instant.now())
                .build();

            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(passwordEncoder.matches("senhaErrada", "$2a$hash")).thenReturn(false);

            assertThatThrownBy(() -> userProfileService.changePassword(userId,
                new ChangePasswordRequest("senhaErrada", "novaSenha")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Senha atual incorreta");
        }

        @Test
        @DisplayName("deve rejeitar conta OAuth sem hash de senha")
        void deveRejeitarContaOAuth() {
            UUID userId = UUID.randomUUID();
            User user = User.builder()
                .id(userId)
                .email("user@test.com")
                .passwordHash(null)
                .createdAt(Instant.now())
                .build();

            when(userRepository.findById(userId)).thenReturn(Optional.of(user));

            assertThatThrownBy(() -> userProfileService.changePassword(userId,
                new ChangePasswordRequest("qualquer", "novaSenha")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("OAuth");
        }
    }
}
