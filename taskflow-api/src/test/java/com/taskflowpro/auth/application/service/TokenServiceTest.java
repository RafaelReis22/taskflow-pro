package com.taskflowpro.auth.application.service;

import com.taskflowpro.auth.application.port.out.AuditLogPort;
import com.taskflowpro.auth.application.port.out.RefreshTokenPort;
import com.taskflowpro.auth.domain.entity.RefreshToken;
import com.taskflowpro.shared.config.AppProperties;
import com.taskflowpro.shared.exception.BusinessException;
import com.taskflowpro.shared.security.jwt.JwtTokenProvider;
import com.taskflowpro.shared.security.util.TokenHashUtils;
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

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("TokenService")
class TokenServiceTest {

    @Mock RefreshTokenPort refreshTokenPort;
    @Mock UserRepositoryPort userRepository;
    @Mock JwtTokenProvider jwtTokenProvider;
    @Mock AuditLogPort auditLog;

    private TokenService tokenService;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        tokenService = new TokenService(refreshTokenPort, userRepository, jwtTokenProvider, auditLog, props);
    }

    @Nested
    @DisplayName("issueTokens()")
    class IssueTokens {

        @Test
        @DisplayName("deve emitir par de tokens para usuário válido")
        void deveEmitirTokensComSucesso() {
            User user = buildUser();
            when(jwtTokenProvider.generateAccessToken(anyString(), anyString(), any(), anyString()))
                .thenReturn("access-jwt");
            when(refreshTokenPort.save(any())).thenAnswer(inv -> inv.getArgument(0));

            TokenService.TokenPair tokens = tokenService.issueTokens(user, "127.0.0.1", "Chrome");

            assertThat(tokens.accessToken()).isEqualTo("access-jwt");
            assertThat(tokens.refreshToken()).isNotBlank();
            assertThat(tokens.refreshTokenExpiresAt()).isAfter(Instant.now());
            verify(refreshTokenPort).save(any(RefreshToken.class));
        }

        @Test
        @DisplayName("deve gerar tokens únicos em cada chamada")
        void deveGerarTokensUnicos() {
            User user = buildUser();
            when(jwtTokenProvider.generateAccessToken(anyString(), anyString(), any(), anyString()))
                .thenReturn("access-jwt");
            when(refreshTokenPort.save(any())).thenAnswer(inv -> inv.getArgument(0));

            TokenService.TokenPair tokens1 = tokenService.issueTokens(user, "127.0.0.1", "Chrome");
            TokenService.TokenPair tokens2 = tokenService.issueTokens(user, "127.0.0.1", "Chrome");

            assertThat(tokens1.refreshToken()).isNotEqualTo(tokens2.refreshToken());
        }
    }

    @Nested
    @DisplayName("rotateRefreshToken()")
    class RotateRefreshToken {

        @Test
        @DisplayName("deve rotacionar tokens com refresh token válido")
        void deveRotacionarTokensComSucesso() {
            String plainToken = TokenHashUtils.generateToken();
            String tokenHash = TokenHashUtils.hash(plainToken);
            User user = buildUser();

            RefreshToken existingToken = validRefreshToken(user, tokenHash);

            when(refreshTokenPort.findByTokenHash(tokenHash)).thenReturn(Optional.of(existingToken));
            when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
            when(jwtTokenProvider.generateAccessToken(anyString(), anyString(), any(), anyString()))
                .thenReturn("new-access-jwt");
            when(refreshTokenPort.save(any())).thenAnswer(inv -> inv.getArgument(0));

            TokenService.TokenPair result = tokenService.rotateRefreshToken(plainToken, "127.0.0.1");

            assertThat(result.accessToken()).isEqualTo("new-access-jwt");
            assertThat(result.refreshToken()).isNotEqualTo(plainToken);
            assertThat(existingToken.isRevoked()).isTrue();
        }

        @Test
        @DisplayName("deve lançar exceção para refresh token inválido")
        void deveLancarExcecaoTokenInvalido() {
            when(refreshTokenPort.findByTokenHash(anyString())).thenReturn(Optional.empty());

            assertThatThrownBy(() -> tokenService.rotateRefreshToken("token-invalido", "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("inválido");
        }

        @Test
        @DisplayName("deve detectar ataque de replay e revogar toda a família")
        void deveDetectarAtaqueDeReplay() {
            String plainToken = TokenHashUtils.generateToken();
            String tokenHash = TokenHashUtils.hash(plainToken);
            User user = buildUser();
            UUID familyId = UUID.randomUUID();

            RefreshToken revokedToken = RefreshToken.builder()
                .id(UUID.randomUUID())
                .user(user)
                .tokenHash(tokenHash)
                .familyId(familyId)
                .revoked(true)
                .revokedAt(Instant.now().minus(1, ChronoUnit.HOURS))
                .revocationReason("token_rotation")
                .expiresAt(Instant.now().plus(6, ChronoUnit.DAYS))
                .build();

            RefreshToken activeFamily = validRefreshToken(user, "other-hash");
            activeFamily.setFamilyId(familyId);

            when(refreshTokenPort.findByTokenHash(tokenHash)).thenReturn(Optional.of(revokedToken));
            when(refreshTokenPort.findAllByFamilyId(familyId)).thenReturn(List.of(activeFamily));
            when(refreshTokenPort.save(any())).thenAnswer(inv -> inv.getArgument(0));

            assertThatThrownBy(() -> tokenService.rotateRefreshToken(plainToken, "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("comprometido");

            verify(refreshTokenPort, times(1)).findAllByFamilyId(familyId);
            verify(refreshTokenPort).save(any());
        }

        @Test
        @DisplayName("deve lançar exceção para refresh token expirado")
        void deveLancarExcecaoTokenExpirado() {
            String plainToken = TokenHashUtils.generateToken();
            String tokenHash = TokenHashUtils.hash(plainToken);
            User user = buildUser();

            RefreshToken expiredToken = RefreshToken.builder()
                .id(UUID.randomUUID())
                .user(user)
                .tokenHash(tokenHash)
                .familyId(UUID.randomUUID())
                .revoked(false)
                .expiresAt(Instant.now().minus(1, ChronoUnit.HOURS))
                .build();

            when(refreshTokenPort.findByTokenHash(tokenHash)).thenReturn(Optional.of(expiredToken));
            when(refreshTokenPort.save(any())).thenReturn(expiredToken);

            assertThatThrownBy(() -> tokenService.rotateRefreshToken(plainToken, "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("expirado");
        }

        @Test
        @DisplayName("deve lançar exceção quando usuário do token não é mais encontrado")
        void deveLancarExcecaoQuandoUsuarioNaoEncontrado() {
            String plainToken = TokenHashUtils.generateToken();
            String tokenHash = TokenHashUtils.hash(plainToken);
            User user = buildUser();
            RefreshToken existingToken = validRefreshToken(user, tokenHash);

            when(refreshTokenPort.findByTokenHash(tokenHash)).thenReturn(Optional.of(existingToken));
            when(userRepository.findById(user.getId())).thenReturn(Optional.empty());

            assertThatThrownBy(() -> tokenService.rotateRefreshToken(plainToken, "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Usuário não encontrado");
        }
    }

    @Nested
    @DisplayName("revokeRefreshToken()")
    class RevokeRefreshToken {

        @Test
        @DisplayName("deve revogar refresh token no logout")
        void deveRevogarTokenNoLogout() {
            String plainToken = TokenHashUtils.generateToken();
            String tokenHash = TokenHashUtils.hash(plainToken);
            User user = buildUser();

            RefreshToken token = validRefreshToken(user, tokenHash);
            when(refreshTokenPort.findByTokenHash(tokenHash)).thenReturn(Optional.of(token));
            when(refreshTokenPort.save(any())).thenReturn(token);

            tokenService.revokeRefreshToken(plainToken, "127.0.0.1");

            ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
            verify(refreshTokenPort).save(captor.capture());
            assertThat(captor.getValue().isRevoked()).isTrue();
            assertThat(captor.getValue().getRevocationReason()).isEqualTo("logout");
        }

        @Test
        @DisplayName("deve ignorar token nulo no logout")
        void deveIgnorarTokenNuloNoLogout() {
            tokenService.revokeRefreshToken(null, "127.0.0.1");
            verify(refreshTokenPort, times(0)).findByTokenHash(any());
        }
    }

    @Nested
    @DisplayName("revokeAllUserTokens()")
    class RevokeAllUserTokens {

        @Test
        @DisplayName("deve revogar todos os refresh tokens do usuário")
        void deveRevogarTodosOsTokens() {
            UUID userId = UUID.randomUUID();

            tokenService.revokeAllUserTokens(userId, "127.0.0.1");

            verify(refreshTokenPort).revokeAllByUserId(userId, "logout");
        }
    }

    @Nested
    @DisplayName("validateAccessToken()")
    class ValidateAccessToken {

        @Test
        @DisplayName("delega validação para o JwtTokenProvider")
        void deveDelegarValidacaoParaOJwtTokenProvider() {
            io.jsonwebtoken.Claims claims = org.mockito.Mockito.mock(io.jsonwebtoken.Claims.class);
            when(jwtTokenProvider.validateToken("token-jwt")).thenReturn(claims);

            io.jsonwebtoken.Claims result = tokenService.validateAccessToken("token-jwt");

            assertThat(result).isSameAs(claims);
        }
    }

    private User buildUser() {
        return User.builder()
            .id(UUID.randomUUID())
            .email("joao@example.com")
            .emailNormalized("joao@example.com")
            .passwordHash("hash")
            .firstName("João")
            .lastName("Silva")
            .status(UserStatus.ACTIVE)
            .build();
    }

    private RefreshToken validRefreshToken(User user, String tokenHash) {
        return RefreshToken.builder()
            .id(UUID.randomUUID())
            .user(user)
            .tokenHash(tokenHash)
            .familyId(UUID.randomUUID())
            .revoked(false)
            .expiresAt(Instant.now().plus(7, ChronoUnit.DAYS))
            .build();
    }
}
