package com.taskflowpro.auth.application.service;

import com.taskflowpro.auth.application.port.out.AuditLogPort;
import com.taskflowpro.auth.application.port.out.RefreshTokenPort;
import com.taskflowpro.auth.domain.entity.RefreshToken;
import com.taskflowpro.auth.domain.enums.AuditAction;
import com.taskflowpro.shared.config.AppProperties;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.shared.security.jwt.JwtTokenProvider;
import com.taskflowpro.shared.security.util.TokenHashUtils;
import com.taskflowpro.user.application.port.out.UserRepositoryPort;
import com.taskflowpro.user.domain.entity.User;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TokenService {

    private static final String REVOKE_REASON_ROTATION = "token_rotation";
    private static final String REVOKE_REASON_REPLAY = "replay_attack";
    private static final String REVOKE_REASON_LOGOUT = "logout";

    private final RefreshTokenPort refreshTokenPort;
    private final UserRepositoryPort userRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final AuditLogPort auditLog;
    private final AppProperties appProperties;

    @Transactional
    public TokenPair issueTokens(User user, String ipAddress, String deviceInfo) {
        String accessToken = jwtTokenProvider.generateAccessToken(
            user.getId().toString(),
            user.getEmail(),
            null,
            user.getRole()
        );

        String plainRefreshToken = TokenHashUtils.generateToken();
        String refreshTokenHash = TokenHashUtils.hash(plainRefreshToken);

        long ttlDays = appProperties.getJwt().getRefreshTokenExpiryDays();

        RefreshToken refreshToken = RefreshToken.builder()
            .user(user)
            .tokenHash(refreshTokenHash)
            .familyId(UUID.randomUUID())
            .deviceInfo(deviceInfo)
            .ipAddress(ipAddress)
            .expiresAt(Instant.now().plus(ttlDays, ChronoUnit.DAYS))
            .build();

        refreshTokenPort.save(refreshToken);

        return new TokenPair(accessToken, plainRefreshToken, refreshToken.getExpiresAt());
    }

    @Transactional
    public TokenPair rotateRefreshToken(String plainRefreshToken, String ipAddress) {
        String tokenHash = TokenHashUtils.hash(plainRefreshToken);

        RefreshToken existing = refreshTokenPort.findByTokenHash(tokenHash)
            .orElseThrow(() -> new BusinessException("Refresh token inválido", HttpStatus.UNAUTHORIZED));

        if (existing.isRevoked()) {
            handleReplayAttack(existing, ipAddress);
            throw new BusinessException("Refresh token comprometido. Faça login novamente.",
                HttpStatus.UNAUTHORIZED);
        }

        if (existing.isExpired()) {
            existing.revoke(REVOKE_REASON_ROTATION);
            refreshTokenPort.save(existing);
            throw new BusinessException("Refresh token expirado. Faça login novamente.",
                HttpStatus.UNAUTHORIZED);
        }

        User user = userRepository.findById(existing.getUser().getId())
            .orElseThrow(() -> new BusinessException("Usuário não encontrado", HttpStatus.UNAUTHORIZED));

        existing.revoke(REVOKE_REASON_ROTATION);
        refreshTokenPort.save(existing);

        String newAccessToken = jwtTokenProvider.generateAccessToken(
            user.getId().toString(),
            user.getEmail(),
            null,
            user.getRole()
        );

        String newPlainRefreshToken = TokenHashUtils.generateToken();
        String newRefreshTokenHash = TokenHashUtils.hash(newPlainRefreshToken);
        long ttlDays = appProperties.getJwt().getRefreshTokenExpiryDays();

        RefreshToken newRefreshToken = RefreshToken.builder()
            .user(user)
            .tokenHash(newRefreshTokenHash)
            .familyId(existing.getFamilyId())
            .deviceInfo(existing.getDeviceInfo())
            .ipAddress(ipAddress)
            .expiresAt(Instant.now().plus(ttlDays, ChronoUnit.DAYS))
            .build();

        refreshTokenPort.save(newRefreshToken);

        auditLog.logSuccess(user.getId(), AuditAction.TOKEN_REFRESHED,
            ipAddress, MDC.get("correlationId"));

        return new TokenPair(newAccessToken, newPlainRefreshToken, newRefreshToken.getExpiresAt());
    }

    @Transactional
    public void revokeRefreshToken(String plainRefreshToken, String ipAddress) {
        if (plainRefreshToken == null || plainRefreshToken.isBlank()) {
            return;
        }
        String tokenHash = TokenHashUtils.hash(plainRefreshToken);

        refreshTokenPort.findByTokenHash(tokenHash).ifPresent(token -> {
            if (!token.isRevoked()) {
                token.revoke(REVOKE_REASON_LOGOUT);
                refreshTokenPort.save(token);
                auditLog.logSuccess(token.getUser().getId(), AuditAction.LOGOUT,
                    ipAddress, MDC.get("correlationId"));
            }
        });
    }

    @Transactional
    public void revokeAllUserTokens(UUID userId, String ipAddress) {
        refreshTokenPort.revokeAllByUserId(userId, REVOKE_REASON_LOGOUT);
        auditLog.logSuccess(userId, AuditAction.TOKEN_REVOKED,
            ipAddress, MDC.get("correlationId"));
    }

    public Claims validateAccessToken(String accessToken) {
        return jwtTokenProvider.validateToken(accessToken);
    }

    private void handleReplayAttack(RefreshToken compromisedToken, String ipAddress) {
        List<RefreshToken> familyTokens = refreshTokenPort
            .findAllByFamilyId(compromisedToken.getFamilyId());

        familyTokens.stream()
            .filter(t -> !t.isRevoked())
            .forEach(t -> {
                t.revoke(REVOKE_REASON_REPLAY);
                refreshTokenPort.save(t);
            });

        UUID userId = compromisedToken.getUser().getId();
        auditLog.logFailure(userId, AuditAction.REPLAY_ATTACK_DETECTED, ipAddress,
            MDC.get("correlationId"), "Token já revogado utilizado novamente");

        log.warn("Ataque de replay detectado: userId={}, familyId={}",
            userId, compromisedToken.getFamilyId());
    }

    public record TokenPair(String accessToken, String refreshToken, Instant refreshTokenExpiresAt) {}
}
