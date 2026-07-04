package com.taskflowpro.user.domain.entity;

import com.taskflowpro.user.domain.enums.UserStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import org.hibernate.annotations.ColumnTransformer;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "users")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "email_normalized", nullable = false, unique = true)
    private String emailNormalized;

    @Column(name = "password_hash")
    private String passwordHash;

    @Column(name = "provider", nullable = false, length = 50)
    @Builder.Default
    private String provider = "local";

    @Column(name = "provider_id", length = 255)
    private String providerId;

    @Column(name = "oauth_code", length = 64)
    private String oauthCode;

    @Column(name = "oauth_code_exp")
    private Instant oauthCodeExp;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(name = "avatar_url", length = 500)
    private String avatarUrl;

    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "user_status", nullable = false)
    @ColumnTransformer(read = "status::text", write = "?::user_status")
    @Builder.Default
    private UserStatus status = UserStatus.PENDING_VERIFICATION;

    @Column(name = "failed_login_attempts", nullable = false)
    @Builder.Default
    private int failedLoginAttempts = 0;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @Column(name = "last_login_ip", columnDefinition = "inet")
    @ColumnTransformer(write = "?::inet")
    private String lastLoginIp;

    @Column(name = "mfa_enabled", nullable = false)
    @Builder.Default
    private boolean mfaEnabled = false;

    @Column(name = "mfa_secret", length = 64)
    private String mfaSecret;

    @Column(name = "mfa_backup_codes", columnDefinition = "TEXT")
    private String mfaBackupCodes;

    // Papel de administrador do SISTEMA (painel /admin) — separado dos
    // papéis de organização/projeto (OWNER/ADMIN/MEMBER etc.), que já são
    // resolvidos via membership, não por aqui.
    @Column(name = "is_system_admin", nullable = false)
    @Builder.Default
    private boolean isSystemAdmin = false;

    @Column(name = "email_verified_at")
    private Instant emailVerifiedAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public boolean isEmailVerified() {
        return emailVerifiedAt != null;
    }

    public boolean isLocked() {
        return lockedUntil != null && Instant.now().isBefore(lockedUntil);
    }

    // Retorna o papel "puro" (sem prefixo ROLE_) — quem monta a
    // GrantedAuthority (UserPrincipal, JwtAuthenticationFilter) é quem
    // decide prefixar. Antes esse método sempre devolvia "ROLE_USER" fixo
    // e ainda tomava outro "ROLE_" em cima no filtro do JWT, virando
    // "ROLE_ROLE_USER" — inofensivo até agora porque nada checava
    // hasRole('USER'), mas quebrava silenciosamente qualquer tentativa de
    // conceder um papel de sistema de verdade (ex: SYSTEM_ADMIN).
    public String getRole() {
        return isSystemAdmin ? "SYSTEM_ADMIN" : "USER";
    }
}
