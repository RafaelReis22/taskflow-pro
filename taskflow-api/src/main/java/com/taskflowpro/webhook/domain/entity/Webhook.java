package com.taskflowpro.webhook.domain.entity;

import com.taskflowpro.webhook.domain.enums.WebhookStatus;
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

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "webhooks")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Webhook {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "project_id")
    private UUID projectId;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String url;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String secret;

    @Enumerated(EnumType.STRING)
    @Column(columnDefinition = "webhook_status", nullable = false)
    @ColumnTransformer(read = "status::text", write = "?::webhook_status")
    private WebhookStatus status;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String events;

    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onPersist() {
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = now;
        }
        if (status == null) {
            status = WebhookStatus.ACTIVE;
        }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public List<String> getEventList() {
        if (events == null || events.isBlank()) {
            return List.of();
        }
        return Arrays.asList(events.split(","));
    }

    public void setEventList(List<String> eventList) {
        this.events = String.join(",", eventList);
    }

    public boolean listensTo(String eventType) {
        return getEventList().contains(eventType);
    }

    public void disable() {
        this.status = WebhookStatus.DISABLED;
    }

    public void markFailed() {
        this.status = WebhookStatus.FAILED;
    }
}
