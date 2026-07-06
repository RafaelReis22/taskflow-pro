package com.taskflowpro.auth.application.service;

import com.taskflowpro.auth.application.dto.request.ForgotPasswordRequest;
import com.taskflowpro.auth.application.dto.request.LoginRequest;
import com.taskflowpro.auth.application.dto.request.RegisterRequest;
import com.taskflowpro.auth.application.dto.request.ResetPasswordRequest;
import com.taskflowpro.auth.application.dto.response.AuthResponse;
import com.taskflowpro.auth.application.dto.response.MessageResponse;
import com.taskflowpro.auth.application.port.out.AuditLogPort;
import com.taskflowpro.auth.application.port.out.EmailServicePort;
import com.taskflowpro.auth.application.port.out.EmailVerificationTokenPort;
import com.taskflowpro.auth.application.port.out.PasswordResetTokenPort;
import com.taskflowpro.auth.domain.entity.EmailVerificationToken;
import com.taskflowpro.auth.domain.entity.PasswordResetToken;
import com.taskflowpro.shared.config.AppProperties;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import com.taskflowpro.user.domain.enums.UserStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService")
class AuthServiceTest {

    @Mock UserRepositoryPort userRepository;
    @Mock EmailVerificationTokenPort emailVerificationTokenPort;
    @Mock PasswordResetTokenPort passwordResetTokenPort;
    @Mock EmailServicePort emailService;
    @Mock AuditLogPort auditLog;
    @Mock PasswordEncoder passwordEncoder;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        authService = new AuthService(
            userRepository, emailVerificationTokenPort, passwordResetTokenPort,
            emailService, auditLog, passwordEncoder, props);
    }

    @Nested
    @DisplayName("register()")
    class Register {

        @Test
        @DisplayName("deve registrar usuário e enviar e-mail de verificação")
        void deveRegistrarUsuarioComSucesso() {
            RegisterRequest request = new RegisterRequest(
                "João", "Silva", "joao@example.com", "Senha@123");

            when(userRepository.existsByEmailNormalized("joao@example.com")).thenReturn(false);
            when(passwordEncoder.encode(anyString())).thenReturn("hash");
            when(userRepository.save(any(User.class))).thenAnswer(inv -> {
                User u = inv.getArgument(0);
                return User.builder()
                    .id(UUID.randomUUID())
                    .email(u.getEmail())
                    .emailNormalized(u.getEmailNormalized())
                    .passwordHash(u.getPasswordHash())
                    .firstName(u.getFirstName())
                    .lastName(u.getLastName())
                    .status(UserStatus.PENDING_VERIFICATION)
                    .build();
            });
            when(emailVerificationTokenPort.save(any())).thenAnswer(inv -> inv.getArgument(0));

            MessageResponse response = authService.register(request, "127.0.0.1");

            assertThat(response.message()).contains("Verifique seu e-mail");
            verify(emailService).sendEmailVerification(anyString(), anyString(), anyString());
            verify(userRepository).save(any(User.class));
        }

        @Test
        @DisplayName("deve lançar exceção quando e-mail já está cadastrado")
        void deveLancarExcecaoEmailDuplicado() {
            RegisterRequest request = new RegisterRequest(
                "João", "Silva", "joao@example.com", "Senha@123");

            when(userRepository.existsByEmailNormalized("joao@example.com")).thenReturn(true);

            assertThatThrownBy(() -> authService.register(request, "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("E-mail já cadastrado");

            verify(userRepository, never()).save(any());
            verify(emailService, never()).sendEmailVerification(any(), any(), any());
        }

        @Test
        @DisplayName("deve normalizar e-mail para minúsculo")
        void deveNormalizarEmail() {
            RegisterRequest request = new RegisterRequest(
                "João", "Silva", "JOAO@EXAMPLE.COM", "Senha@123");

            when(userRepository.existsByEmailNormalized("joao@example.com")).thenReturn(false);
            when(passwordEncoder.encode(anyString())).thenReturn("hash");
            when(userRepository.save(any(User.class))).thenAnswer(inv -> {
                User u = inv.getArgument(0);
                return User.builder().id(UUID.randomUUID())
                    .email(u.getEmail()).emailNormalized(u.getEmailNormalized())
                    .firstName(u.getFirstName()).lastName(u.getLastName())
                    .passwordHash("hash").status(UserStatus.PENDING_VERIFICATION).build();
            });
            when(emailVerificationTokenPort.save(any())).thenAnswer(inv -> inv.getArgument(0));

            authService.register(request, "127.0.0.1");

            ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
            verify(userRepository).save(captor.capture());
            assertThat(captor.getValue().getEmailNormalized()).isEqualTo("joao@example.com");
        }
    }

    @Nested
    @DisplayName("login()")
    class Login {

        @Test
        @DisplayName("deve autenticar usuário com credenciais válidas")
        void deveAutenticarComSucesso() {
            User user = activeUser();
            when(userRepository.findByEmailNormalized("joao@example.com"))
                .thenReturn(Optional.of(user));
            when(passwordEncoder.matches("Senha@123", "hash")).thenReturn(true);
            when(userRepository.save(any())).thenReturn(user);

            AuthResponse response = authService.login(
                new LoginRequest("joao@example.com", "Senha@123"), "127.0.0.1");

            assertThat(response.email()).isEqualTo("joao@example.com");
            assertThat(response.emailVerified()).isTrue();
        }

        @Test
        @DisplayName("deve lançar exceção para usuário inexistente")
        void deveLancarExcecaoUsuarioNaoEncontrado() {
            when(userRepository.findByEmailNormalized(anyString())).thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.login(
                new LoginRequest("ninguem@example.com", "Senha@123"), "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Credenciais inválidas");
        }

        @Test
        @DisplayName("deve lançar exceção para senha incorreta")
        void deveLancarExcecaoSenhaIncorreta() {
            User user = activeUser();
            when(userRepository.findByEmailNormalized(anyString())).thenReturn(Optional.of(user));
            when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);
            when(userRepository.save(any())).thenReturn(user);

            assertThatThrownBy(() -> authService.login(
                new LoginRequest("joao@example.com", "senha_errada"), "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Credenciais inválidas");
        }

        @Test
        @DisplayName("deve lançar exceção quando conta está bloqueada")
        void deveLancarExcecaoContaBloqueada() {
            User user = activeUser();
            user.setLockedUntil(Instant.now().plus(30, ChronoUnit.MINUTES));
            when(userRepository.findByEmailNormalized(anyString())).thenReturn(Optional.of(user));

            assertThatThrownBy(() -> authService.login(
                new LoginRequest("joao@example.com", "Senha@123"), "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("bloqueada");
        }

        @Test
        @DisplayName("deve lançar exceção quando e-mail não foi verificado")
        void deveLancarExcecaoEmailNaoVerificado() {
            User user = User.builder()
                .id(UUID.randomUUID())
                .email("joao@example.com")
                .emailNormalized("joao@example.com")
                .passwordHash("hash")
                .firstName("João")
                .lastName("Silva")
                .status(UserStatus.PENDING_VERIFICATION)
                .build();

            when(userRepository.findByEmailNormalized(anyString())).thenReturn(Optional.of(user));
            when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);

            assertThatThrownBy(() -> authService.login(
                new LoginRequest("joao@example.com", "Senha@123"), "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("E-mail não verificado");
        }

        @Test
        @DisplayName("deve bloquear conta após 5 tentativas falhas")
        void deveBloqueiarContaApos5Tentativas() {
            User user = activeUser();
            user.setFailedLoginAttempts(4);
            when(userRepository.findByEmailNormalized(anyString())).thenReturn(Optional.of(user));
            when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);
            when(userRepository.save(any())).thenReturn(user);

            assertThatThrownBy(() -> authService.login(
                new LoginRequest("joao@example.com", "errada"), "127.0.0.1"))
                .isInstanceOf(BusinessException.class);

            ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
            verify(userRepository).save(captor.capture());
            assertThat(captor.getValue().getLockedUntil()).isNotNull();
        }

        @Test
        @DisplayName("deve lançar exceção quando conta está suspensa")
        void deveLancarExcecaoContaSuspensa() {
            User user = User.builder()
                .id(UUID.randomUUID())
                .email("joao@example.com")
                .emailNormalized("joao@example.com")
                .passwordHash("hash")
                .firstName("João")
                .lastName("Silva")
                .status(UserStatus.SUSPENDED)
                .emailVerifiedAt(Instant.now().minus(1, ChronoUnit.DAYS))
                .build();
            when(userRepository.findByEmailNormalized(anyString())).thenReturn(Optional.of(user));
            when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);

            assertThatThrownBy(() -> authService.login(
                new LoginRequest("joao@example.com", "Senha@123"), "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Conta inativa ou suspensa");
        }

        @Test
        @DisplayName("deve zerar tentativas de login falhas anteriores ao autenticar com sucesso")
        void deveZerarTentativasFalhasAoAutenticar() {
            User user = activeUser();
            user.setFailedLoginAttempts(3);
            when(userRepository.findByEmailNormalized(anyString())).thenReturn(Optional.of(user));
            when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);
            when(userRepository.save(any())).thenReturn(user);

            authService.login(new LoginRequest("joao@example.com", "Senha@123"), "127.0.0.1");

            ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
            verify(userRepository).save(captor.capture());
            assertThat(captor.getValue().getFailedLoginAttempts()).isZero();
            assertThat(captor.getValue().getLockedUntil()).isNull();
        }
    }

    @Nested
    @DisplayName("verifyEmail()")
    class VerifyEmail {

        @Test
        @DisplayName("deve verificar e-mail com token válido")
        void deveVerificarEmailComSucesso() {
            User user = User.builder()
                .id(UUID.randomUUID())
                .email("joao@example.com")
                .emailNormalized("joao@example.com")
                .passwordHash("hash")
                .firstName("João").lastName("Silva")
                .status(UserStatus.PENDING_VERIFICATION)
                .build();

            String plainToken = "valid-token-abc123";
            String tokenHash = com.taskflowpro.shared.security.util.TokenHashUtils.hash(plainToken);

            EmailVerificationToken verificationToken = EmailVerificationToken.builder()
                .id(UUID.randomUUID())
                .user(user)
                .tokenHash(tokenHash)
                .expiresAt(Instant.now().plus(24, ChronoUnit.HOURS))
                .build();

            when(emailVerificationTokenPort.findByTokenHash(tokenHash))
                .thenReturn(Optional.of(verificationToken));
            when(userRepository.save(any())).thenReturn(user);
            when(emailVerificationTokenPort.save(any())).thenReturn(verificationToken);

            MessageResponse response = authService.verifyEmail(plainToken);

            assertThat(response.message()).contains("E-mail verificado");
            verify(userRepository).save(any(User.class));
        }

        @Test
        @DisplayName("deve lançar exceção para token inválido")
        void deveLancarExcecaoTokenInvalido() {
            when(emailVerificationTokenPort.findByTokenHash(anyString()))
                .thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.verifyEmail("token-invalido"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Token inválido");
        }

        @Test
        @DisplayName("deve lançar exceção para token expirado")
        void deveLancarExcecaoTokenExpirado() {
            User user = activeUser();
            String plainToken = "expired-token";
            String tokenHash = com.taskflowpro.shared.security.util.TokenHashUtils.hash(plainToken);

            EmailVerificationToken expiredToken = EmailVerificationToken.builder()
                .id(UUID.randomUUID())
                .user(user)
                .tokenHash(tokenHash)
                .expiresAt(Instant.now().minus(1, ChronoUnit.HOURS))
                .build();

            when(emailVerificationTokenPort.findByTokenHash(tokenHash))
                .thenReturn(Optional.of(expiredToken));

            assertThatThrownBy(() -> authService.verifyEmail(plainToken))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("expirado");
        }
    }

    @Nested
    @DisplayName("forgotPassword()")
    class ForgotPassword {

        @Test
        @DisplayName("deve enviar e-mail de reset para usuário existente")
        void deveEnviarEmailResetParaUsuarioExistente() {
            User user = activeUser();
            when(userRepository.findByEmailNormalized("joao@example.com"))
                .thenReturn(Optional.of(user));
            when(passwordResetTokenPort.save(any())).thenAnswer(inv -> inv.getArgument(0));

            MessageResponse response = authService.forgotPassword(
                new ForgotPasswordRequest("joao@example.com"), "127.0.0.1");

            assertThat(response.message()).contains("Se o e-mail estiver cadastrado");
            verify(emailService).sendPasswordReset(anyString(), anyString(), anyString());
        }

        @Test
        @DisplayName("deve retornar mensagem genérica para e-mail não cadastrado")
        void deveRetornarMensagemGenericaEmailInexistente() {
            when(userRepository.findByEmailNormalized(anyString())).thenReturn(Optional.empty());

            MessageResponse response = authService.forgotPassword(
                new ForgotPasswordRequest("ninguem@example.com"), "127.0.0.1");

            assertThat(response.message()).contains("Se o e-mail estiver cadastrado");
            verify(emailService, never()).sendPasswordReset(any(), any(), any());
        }
    }

    @Nested
    @DisplayName("resetPassword()")
    class ResetPassword {

        @Test
        @DisplayName("deve redefinir senha com token válido")
        void deveRedefinirSenhaComSucesso() {
            User user = activeUser();
            String plainToken = "reset-token";
            String tokenHash = com.taskflowpro.shared.security.util.TokenHashUtils.hash(plainToken);

            PasswordResetToken resetToken = PasswordResetToken.builder()
                .id(UUID.randomUUID())
                .user(user)
                .tokenHash(tokenHash)
                .expiresAt(Instant.now().plus(1, ChronoUnit.HOURS))
                .build();

            when(passwordResetTokenPort.findByTokenHash(tokenHash))
                .thenReturn(Optional.of(resetToken));
            when(passwordEncoder.encode(anyString())).thenReturn("novoHash");
            when(userRepository.save(any())).thenReturn(user);
            when(passwordResetTokenPort.save(any())).thenReturn(resetToken);

            MessageResponse response = authService.resetPassword(
                new ResetPasswordRequest(plainToken, "NovaSenha@456"), "127.0.0.1");

            assertThat(response.message()).contains("Senha redefinida");
            verify(passwordEncoder).encode("NovaSenha@456");
            verify(userRepository).save(any(User.class));
        }

        @Test
        @DisplayName("deve lançar exceção para token de reset inválido")
        void deveLancarExcecaoTokenResetInvalido() {
            when(passwordResetTokenPort.findByTokenHash(anyString())).thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.resetPassword(
                new ResetPasswordRequest("invalido", "NovaSenha@456"), "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Token inválido");
        }

        @Test
        @DisplayName("deve lançar exceção para token de reset já expirado")
        void deveLancarExcecaoTokenResetExpirado() {
            User user = activeUser();
            String plainToken = "reset-token-expirado";
            String tokenHash = com.taskflowpro.shared.security.util.TokenHashUtils.hash(plainToken);
            PasswordResetToken tokenExpirado = PasswordResetToken.builder()
                .id(UUID.randomUUID())
                .user(user)
                .tokenHash(tokenHash)
                .expiresAt(Instant.now().minus(1, ChronoUnit.HOURS))
                .build();
            when(passwordResetTokenPort.findByTokenHash(tokenHash))
                .thenReturn(Optional.of(tokenExpirado));

            assertThatThrownBy(() -> authService.resetPassword(
                new ResetPasswordRequest(plainToken, "NovaSenha@456"), "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Token expirado ou já utilizado");
        }

        @Test
        @DisplayName("deve lançar exceção para token de reset já utilizado")
        void deveLancarExcecaoTokenResetJaUtilizado() {
            User user = activeUser();
            String plainToken = "reset-token-usado";
            String tokenHash = com.taskflowpro.shared.security.util.TokenHashUtils.hash(plainToken);
            PasswordResetToken tokenUsado = PasswordResetToken.builder()
                .id(UUID.randomUUID())
                .user(user)
                .tokenHash(tokenHash)
                .expiresAt(Instant.now().plus(1, ChronoUnit.HOURS))
                .usedAt(Instant.now().minus(5, ChronoUnit.MINUTES))
                .build();
            when(passwordResetTokenPort.findByTokenHash(tokenHash))
                .thenReturn(Optional.of(tokenUsado));

            assertThatThrownBy(() -> authService.resetPassword(
                new ResetPasswordRequest(plainToken, "NovaSenha@456"), "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Token expirado ou já utilizado");
        }
    }

    @Nested
    @DisplayName("getUserInfo()")
    class GetUserInfo {

        @Test
        @DisplayName("deve retornar informações do usuário autenticado")
        void deveRetornarInformacoesDoUsuario() {
            User user = activeUser();
            when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

            AuthResponse response = authService.getUserInfo(user.getId().toString());

            assertThat(response.id()).isEqualTo(user.getId());
            assertThat(response.email()).isEqualTo("joao@example.com");
            assertThat(response.firstName()).isEqualTo("João");
        }

        @Test
        @DisplayName("deve lançar exceção quando usuário não é encontrado")
        void deveLancarExcecaoQuandoUsuarioNaoEncontrado() {
            UUID userId = UUID.randomUUID();
            when(userRepository.findById(userId)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.getUserInfo(userId.toString()))
                .isInstanceOf(com.taskflowpro.shared.exception.ResourceNotFoundException.class);
        }
    }

    private User activeUser() {
        return User.builder()
            .id(UUID.randomUUID())
            .email("joao@example.com")
            .emailNormalized("joao@example.com")
            .passwordHash("hash")
            .firstName("João")
            .lastName("Silva")
            .status(UserStatus.ACTIVE)
            .emailVerifiedAt(Instant.now().minus(1, ChronoUnit.DAYS))
            .build();
    }
}
