package com.taskflowpro.user.application.service;

import com.taskflowpro.attachment.application.port.out.AttachmentStoragePort;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserProfileService")
class UserProfileServiceTest {

    @Mock
    private UserRepositoryPort userRepository;

    @Mock
    private AttachmentStoragePort storagePort;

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

    @Nested
    @DisplayName("updateAvatar")
    class UpdateAvatar {

        @Test
        @DisplayName("armazena a nova foto, atualiza o usuário e remove a foto anterior")
        void deveArmazenarNovaFotoERemoverAnterior() {
            UUID userId = UUID.randomUUID();
            User user = User.builder().id(userId).email("user@test.com")
                .avatarUrl("avatars/old/antiga.png").createdAt(Instant.now()).build();
            MockMultipartFile file = new MockMultipartFile(
                "file", "foto.png", "image/png", "conteudo".getBytes());

            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(storagePort.store(anyString(), any(), anyLong(), anyString()))
                .thenReturn("avatars/" + userId + "/nova.png");
            when(userRepository.save(any())).thenReturn(user);

            userProfileService.updateAvatar(userId, file);

            assertThat(user.getAvatarUrl()).contains(".png");
            verify(storagePort).delete("avatars/old/antiga.png");
        }

        @Test
        @DisplayName("não remove foto anterior quando usuário não tinha foto")
        void naoDeveRemoverFotoQuandoNaoHaviaAnterior() {
            UUID userId = UUID.randomUUID();
            User user = User.builder().id(userId).email("user@test.com").createdAt(Instant.now()).build();
            MockMultipartFile file = new MockMultipartFile(
                "file", "foto.jpg", "image/jpeg", "conteudo".getBytes());

            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(storagePort.store(anyString(), any(), anyLong(), anyString()))
                .thenReturn("avatars/" + userId + "/nova.jpg");
            when(userRepository.save(any())).thenReturn(user);

            userProfileService.updateAvatar(userId, file);

            verify(storagePort, never()).delete(any());
        }

        @Test
        @DisplayName("rejeita arquivo vazio")
        void deveRejeitarArquivoVazio() {
            UUID userId = UUID.randomUUID();
            User user = User.builder().id(userId).email("user@test.com").createdAt(Instant.now()).build();
            MockMultipartFile file = new MockMultipartFile("file", "vazio.png", "image/png", new byte[0]);

            when(userRepository.findById(userId)).thenReturn(Optional.of(user));

            assertThatThrownBy(() -> userProfileService.updateAvatar(userId, file))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("vazio");
        }

        @Test
        @DisplayName("rejeita arquivo maior que o limite de 5MB")
        void deveRejeitarArquivoMuitoGrande() {
            UUID userId = UUID.randomUUID();
            User user = User.builder().id(userId).email("user@test.com").createdAt(Instant.now()).build();
            byte[] conteudoGrande = new byte[6 * 1024 * 1024];
            MockMultipartFile file = new MockMultipartFile(
                "file", "grande.png", "image/png", conteudoGrande);

            when(userRepository.findById(userId)).thenReturn(Optional.of(user));

            assertThatThrownBy(() -> userProfileService.updateAvatar(userId, file))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("5 MB");
        }

        @Test
        @DisplayName("rejeita formato de arquivo não suportado")
        void deveRejeitarFormatoNaoSuportado() {
            UUID userId = UUID.randomUUID();
            User user = User.builder().id(userId).email("user@test.com").createdAt(Instant.now()).build();
            MockMultipartFile file = new MockMultipartFile(
                "file", "documento.pdf", "application/pdf", "conteudo".getBytes());

            when(userRepository.findById(userId)).thenReturn(Optional.of(user));

            assertThatThrownBy(() -> userProfileService.updateAvatar(userId, file))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Formato não suportado");
        }
    }

    @Nested
    @DisplayName("getAvatarStream")
    class GetAvatarStream {

        @Test
        @DisplayName("retorna o stream e o mime type inferido pela extensão")
        void deveRetornarStreamEMimeType() {
            UUID userId = UUID.randomUUID();
            User user = User.builder().id(userId).email("user@test.com")
                .avatarUrl("avatars/" + userId + "/foto.webp").createdAt(Instant.now()).build();
            InputStream stream = new ByteArrayInputStream("dados".getBytes());

            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(storagePort.retrieve("avatars/" + userId + "/foto.webp")).thenReturn(stream);

            UserProfileService.AvatarContent content = userProfileService.getAvatarStream(userId);

            assertThat(content.mimeType()).isEqualTo("image/webp");
            assertThat(content.stream()).isSameAs(stream);
        }

        @Test
        @DisplayName("infere image/png a partir da extensão .png")
        void deveInferirImagePng() {
            UUID userId = UUID.randomUUID();
            User user = User.builder().id(userId).email("user@test.com")
                .avatarUrl("avatars/" + userId + "/foto.png").createdAt(Instant.now()).build();
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(storagePort.retrieve(any())).thenReturn(new ByteArrayInputStream(new byte[0]));

            UserProfileService.AvatarContent content = userProfileService.getAvatarStream(userId);

            assertThat(content.mimeType()).isEqualTo("image/png");
        }

        @Test
        @DisplayName("infere image/jpeg a partir da extensão .jpg")
        void deveInferirImageJpeg() {
            UUID userId = UUID.randomUUID();
            User user = User.builder().id(userId).email("user@test.com")
                .avatarUrl("avatars/" + userId + "/foto.jpg").createdAt(Instant.now()).build();
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(storagePort.retrieve(any())).thenReturn(new ByteArrayInputStream(new byte[0]));

            UserProfileService.AvatarContent content = userProfileService.getAvatarStream(userId);

            assertThat(content.mimeType()).isEqualTo("image/jpeg");
        }

        @Test
        @DisplayName("infere image/gif a partir da extensão .gif")
        void deveInferirImageGif() {
            UUID userId = UUID.randomUUID();
            User user = User.builder().id(userId).email("user@test.com")
                .avatarUrl("avatars/" + userId + "/foto.gif").createdAt(Instant.now()).build();
            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(storagePort.retrieve(any())).thenReturn(new ByteArrayInputStream(new byte[0]));

            UserProfileService.AvatarContent content = userProfileService.getAvatarStream(userId);

            assertThat(content.mimeType()).isEqualTo("image/gif");
        }

        @Test
        @DisplayName("retorna octet-stream quando a extensão é desconhecida")
        void deveRetornarOctetStreamParaExtensaoDesconhecida() {
            UUID userId = UUID.randomUUID();
            User user = User.builder().id(userId).email("user@test.com")
                .avatarUrl("avatars/" + userId + "/arquivo.bin").createdAt(Instant.now()).build();

            when(userRepository.findById(userId)).thenReturn(Optional.of(user));
            when(storagePort.retrieve(any())).thenReturn(new ByteArrayInputStream(new byte[0]));

            UserProfileService.AvatarContent content = userProfileService.getAvatarStream(userId);

            assertThat(content.mimeType()).isEqualTo("application/octet-stream");
        }

        @Test
        @DisplayName("lança exceção quando o usuário não tem foto de perfil")
        void deveLancarExcecaoSemFotoDePerfil() {
            UUID userId = UUID.randomUUID();
            User user = User.builder().id(userId).email("user@test.com").createdAt(Instant.now()).build();

            when(userRepository.findById(userId)).thenReturn(Optional.of(user));

            assertThatThrownBy(() -> userProfileService.getAvatarStream(userId))
                .isInstanceOf(ResourceNotFoundException.class);
        }
    }
}
