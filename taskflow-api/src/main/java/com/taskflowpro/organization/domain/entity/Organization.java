package com.taskflowpro.organization.domain.entity;

import com.taskflowpro.organization.domain.enums.OrganizationPlan;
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
@Table(name = "organizations")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Organization {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(nullable = false, length = 100, unique = true)
    private String slug;

    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "organization_plan", nullable = false)
    @ColumnTransformer(read = "plan::text", write = "?::organization_plan")
    @Builder.Default
    private OrganizationPlan plan = OrganizationPlan.FREE;

    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    @Column(name = "logo_url", length = 500)
    private String logoUrl;

    @Column(length = 255)
    private String website;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    @Builder.Default
    private Map<String, Object> settings = Map.of();

    @Column(name = "max_members", nullable = false)
    @Builder.Default
    private int maxMembers = 5;

    @Column(name = "max_projects", nullable = false)
    @Builder.Default
    private int maxProjects = 3;

    @Column(name = "billing_email", length = 255)
    private String billingEmail;

    @Column(name = "billing_name", length = 255)
    private String billingName;

    @Column(name = "cnpj", length = 18)
    private String cnpj;

    @Column(name = "ie", length = 30)
    private String ie;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "billing_address", columnDefinition = "jsonb", nullable = false)
    @Builder.Default
    private Map<String, Object> billingAddress = Map.of();

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "created_by")
    private UUID createdBy;

    @Column(name = "updated_by")
    private UUID updatedBy;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public boolean isDeleted() {
        return deletedAt != null;
    }

    public boolean isOwner(UUID userId) {
        return ownerId.equals(userId);
    }
}
