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
import com.taskflowpro.auth.domain.enums.AuditAction;
import com.taskflowpro.shared.config.AppProperties;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.shared.exception.ResourceNotFoundException;
import com.taskflowpro.shared.security.util.TokenHashUtils;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import com.taskflowpro.user.domain.enums.UserStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String INVALID_CREDENTIALS_MSG = "Credenciais inválidas";

    private final UserRepositoryPort userRepository;
    private final EmailVerificationTokenPort emailVerificationTokenPort;
    private final PasswordResetTokenPort passwordResetTokenPort;
    private final EmailServicePort emailService;
    private final AuditLogPort auditLog;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;

    @Transactional
    public MessageResponse register(RegisterRequest request, String ipAddress) {
        String normalizedEmail = request.email().trim().toLowerCase();

        if (userRepository.existsByEmailNormalized(normalizedEmail)) {
            throw new BusinessException("E-mail já cadastrado", HttpStatus.CONFLICT);
        }

        User user = User.builder()
            .email(request.email().trim())
            .emailNormalized(normalizedEmail)
            .passwordHash(passwordEncoder.encode(request.password()))
            .firstName(request.firstName().trim())
            .lastName(request.lastName().trim())
            .status(UserStatus.PENDING_VERIFICATION)
            .build();

        user = userRepository.save(user);

        String token = sendEmailVerificationToken(user);
        emailService.sendEmailVerification(user.getEmail(), user.getFirstName(), token);

        auditLog.logSuccess(user.getId(), AuditAction.EMAIL_VERIFIED,
            ipAddress, MDC.get("correlationId"));

        log.info("Novo usuário registrado: userId={}", user.getId());
        return new MessageResponse("Cadastro realizado. Verifique seu e-mail para ativar a conta.");
    }

    @Transactional
    public AuthResponse login(LoginRequest request, String ipAddress) {
        String normalizedEmail = request.email().trim().toLowerCase();

        User user = userRepository.findByEmailNormalized(normalizedEmail)
            .orElseThrow(() -> {
                auditLog.logFailure(null, AuditAction.LOGIN_FAILED, ipAddress,
                    MDC.get("correlationId"), "Usuário não encontrado");
                return new BusinessException(INVALID_CREDENTIALS_MSG, HttpStatus.UNAUTHORIZED);
            });

        if (user.isLocked()) {
            auditLog.logFailure(user.getId(), AuditAction.ACCOUNT_LOCKED, ipAddress,
                MDC.get("correlationId"), "Conta bloqueada temporariamente");
            throw new BusinessException(
                "Conta bloqueada temporariamente. Tente novamente mais tarde.",
                HttpStatus.TOO_MANY_REQUESTS);
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            handleFailedLoginAttempt(user, ipAddress);
            throw new BusinessException(INVALID_CREDENTIALS_MSG, HttpStatus.UNAUTHORIZED);
        }

        if (user.getStatus() == UserStatus.PENDING_VERIFICATION) {
            throw new BusinessException(
                "E-mail não verificado. Verifique sua caixa de entrada.",
                HttpStatus.FORBIDDEN);
        }

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new BusinessException("Conta inativa ou suspensa.", HttpStatus.FORBIDDEN);
        }

        resetFailedLoginAttempts(user, ipAddress);

        // Antes disso, MFA podia ser ativado (POST /mfa/enable) mas nunca
        // era checado aqui — o cadastro existia, mas não protegia login
        // nenhum. O frontend já esperava esse contrato (mfaRequired +
        // userId) desde sempre, só o backend nunca implementava a parte
        // dele: sem isso, o AuthController emitia token completo mesmo
        // pra quem tinha MFA ativado.
        if (user.isMfaEnabled()) {
            return AuthResponse.mfaRequired(user.getId());
        }

        return AuthResponse.of(
            user.getId(),
            user.getFirstName(),
            user.getLastName(),
            user.getEmail(),
            user.getRole(),
            user.isEmailVerified()
        );
    }

    @Transactional
    public MessageResponse verifyEmail(String token) {
        String tokenHash = TokenHashUtils.hash(token);

        EmailVerificationToken verificationToken = emailVerificationTokenPort
            .findByTokenHash(tokenHash)
            .orElseThrow(() -> new BusinessException("Token inválido ou expirado", HttpStatus.BAD_REQUEST));

        if (!verificationToken.isValid()) {
            throw new BusinessException("Token expirado ou já utilizado", HttpStatus.BAD_REQUEST);
        }

        User user = verificationToken.getUser();
        user.setEmailVerifiedAt(Instant.now());
        user.setStatus(UserStatus.ACTIVE);
        userRepository.save(user);

        verificationToken.setUsedAt(Instant.now());
        emailVerificationTokenPort.save(verificationToken);

        auditLog.logSuccess(user.getId(), AuditAction.EMAIL_VERIFIED,
            null, MDC.get("correlationId"));

        emailService.sendWelcome(user.getEmail(), user.getFirstName());

        return new MessageResponse("E-mail verificado com sucesso. Sua conta está ativa.");
    }

    @Transactional
    public MessageResponse forgotPassword(ForgotPasswordRequest request, String ipAddress) {
        String normalizedEmail = request.email().trim().toLowerCase();

        userRepository.findByEmailNormalized(normalizedEmail).ifPresent(user -> {
            passwordResetTokenPort.deleteAllByUserId(user.getId());

            String token = TokenHashUtils.generateToken();
            String tokenHash = TokenHashUtils.hash(token);

            PasswordResetToken resetToken = PasswordResetToken.builder()
                .user(user)
                .tokenHash(tokenHash)
                .expiresAt(Instant.now().plus(1, ChronoUnit.HOURS))
                .build();

            passwordResetTokenPort.save(resetToken);
            emailService.sendPasswordReset(user.getEmail(), user.getFirstName(), token);

            auditLog.logSuccess(user.getId(), AuditAction.PASSWORD_RESET_REQUESTED,
                ipAddress, MDC.get("correlationId"));
        });

        return new MessageResponse(
            "Se o e-mail estiver cadastrado, você receberá as instruções em breve.");
    }

    @Transactional
    public MessageResponse resetPassword(ResetPasswordRequest request, String ipAddress) {
        String tokenHash = TokenHashUtils.hash(request.token());

        PasswordResetToken resetToken = passwordResetTokenPort.findByTokenHash(tokenHash)
            .orElseThrow(() -> new BusinessException("Token inválido ou expirado", HttpStatus.BAD_REQUEST));

        if (!resetToken.isValid()) {
            throw new BusinessException("Token expirado ou já utilizado", HttpStatus.BAD_REQUEST);
        }

        User user = resetToken.getUser();
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);

        resetToken.setUsedAt(Instant.now());
        passwordResetTokenPort.save(resetToken);

        auditLog.logSuccess(user.getId(), AuditAction.PASSWORD_RESET_COMPLETED,
            ipAddress, MDC.get("correlationId"));

        return new MessageResponse("Senha redefinida com sucesso.");
    }

    public AuthResponse getUserInfo(String userId) {
        User user = userRepository.findById(java.util.UUID.fromString(userId))
            .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado"));

        return AuthResponse.of(
            user.getId(),
            user.getFirstName(),
            user.getLastName(),
            user.getEmail(),
            user.getRole(),
            user.isEmailVerified()
        );
    }

    private String sendEmailVerificationToken(User user) {
        emailVerificationTokenPort.deleteAllByUserId(user.getId());

        String token = TokenHashUtils.generateToken();
        String tokenHash = TokenHashUtils.hash(token);

        EmailVerificationToken verificationToken = EmailVerificationToken.builder()
            .user(user)
            .tokenHash(tokenHash)
            .expiresAt(Instant.now().plus(24, ChronoUnit.HOURS))
            .build();

        emailVerificationTokenPort.save(verificationToken);
        return token;
    }

    private void handleFailedLoginAttempt(User user, String ipAddress) {
        int maxAttempts = appProperties.getSecurity().getAccountLockout().getMaxFailedAttempts();
        int lockoutMinutes = appProperties.getSecurity().getAccountLockout().getLockoutDurationMinutes();

        user.setFailedLoginAttempts(user.getFailedLoginAttempts() + 1);

        if (user.getFailedLoginAttempts() >= maxAttempts) {
            user.setLockedUntil(Instant.now().plus(lockoutMinutes, ChronoUnit.MINUTES));
            auditLog.logFailure(user.getId(), AuditAction.ACCOUNT_LOCKED, ipAddress,
                MDC.get("correlationId"), "Máximo de tentativas atingido");
            log.warn("Conta bloqueada após {} tentativas: userId={}", maxAttempts, user.getId());
        } else {
            auditLog.logFailure(user.getId(), AuditAction.LOGIN_FAILED, ipAddress,
                MDC.get("correlationId"), "Senha incorreta");
        }

        userRepository.save(user);
    }

    private void resetFailedLoginAttempts(User user, String ipAddress) {
        if (user.getFailedLoginAttempts() > 0) {
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);
        }
        user.setLastLoginAt(Instant.now());
        user.setLastLoginIp(ipAddress);
        userRepository.save(user);

        auditLog.logSuccess(user.getId(), AuditAction.LOGIN, ipAddress, MDC.get("correlationId"));
    }
}
