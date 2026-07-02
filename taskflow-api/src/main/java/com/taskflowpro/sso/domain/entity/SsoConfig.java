package com.taskflowpro.sso.domain.entity;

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
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnTransformer;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "sso_configs")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SsoConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "organization_id", nullable = false, unique = true)
    private UUID organizationId;

    // columnDefinition sozinho só define o DDL — sem ColumnTransformer,
    // Hibernate manda o bind param como varchar puro e o Postgres rejeita
    // (coluna é do tipo enum nativo sso_protocol). Mesmo padrão já usado em
    // Subscription.plan/status; sem isso, upsert() de SSO nunca conseguia
    // salvar nada, mesmo depois de corrigida a autorização.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @ColumnTransformer(read = "protocol::text", write = "?::sso_protocol")
    @Builder.Default
    private SsoProtocol protocol = SsoProtocol.OIDC;

    @Column(nullable = false)
    @Builder.Default
    private boolean enabled = false;

    @Column(name = "client_id")
    private String clientId;

    @Column(name = "client_secret")
    private String clientSecret;

    @Column(name = "issuer_url")
    private String issuerUrl;

    @Column(name = "idp_metadata_url")
    private String idpMetadataUrl;

    @Column(name = "idp_entity_id")
    private String idpEntityId;

    @Column(name = "idp_sso_url")
    private String idpSsoUrl;

    @Column(name = "sp_entity_id")
    private String spEntityId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "attribute_mapping", columnDefinition = "jsonb", nullable = false)
    @Builder.Default
    private Map<String, Object> attributeMapping = Map.of();

    // Só armazena o domínio — redirecionamento automático de login por
    // domínio ainda não está implementado (feature maior, à parte).
    @Column(name = "email_domain")
    private String emailDomain;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void prePersist() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    public enum SsoProtocol {
        SAML, OIDC
    }
}
