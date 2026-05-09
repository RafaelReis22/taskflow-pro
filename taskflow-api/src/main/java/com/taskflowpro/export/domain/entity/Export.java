package com.taskflowpro.export.domain.entity;

import com.taskflowpro.export.domain.enums.ExportFormat;
import com.taskflowpro.export.domain.enums.ExportStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnTransformer;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "exports")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Export {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "project_id")
    private UUID projectId;

    @Column(name = "requested_by", nullable = false)
    private UUID requestedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "format", columnDefinition = "export_format", nullable = false)
    @ColumnTransformer(read = "format::text", write = "?::export_format")
    private ExportFormat format;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", columnDefinition = "export_status", nullable = false)
    @ColumnTransformer(read = "status::text", write = "?::export_status")
    @Builder.Default
    private ExportStatus status = ExportStatus.PENDING;

    @Column(name = "storage_key", columnDefinition = "TEXT")
    private String storageKey;

    @Column(name = "file_name", length = 500)
    private String fileName;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "row_count")
    private Integer rowCount;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onPersist() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
        if (status == null) {
            status = ExportStatus.PENDING;
        }
    }

    public void markProcessing() {
        this.status = ExportStatus.PROCESSING;
        this.startedAt = Instant.now();
    }

    public void markDone(String storageKey, String fileName, int rowCount, Instant expiresAt) {
        this.status = ExportStatus.DONE;
        this.storageKey = storageKey;
        this.fileName = fileName;
        this.rowCount = rowCount;
        this.completedAt = Instant.now();
        this.expiresAt = expiresAt;
    }

    public void markFailed(String errorMessage) {
        this.status = ExportStatus.FAILED;
        this.errorMessage = errorMessage;
        this.completedAt = Instant.now();
    }

    public boolean isExpired() {
        return expiresAt != null && Instant.now().isAfter(expiresAt);
    }

    public boolean isDownloadable() {
        return status == ExportStatus.DONE && !isExpired() && storageKey != null;
    }
}
