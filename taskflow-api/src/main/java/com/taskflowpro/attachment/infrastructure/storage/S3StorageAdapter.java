package com.taskflowpro.attachment.infrastructure.storage;

import com.taskflowpro.attachment.application.port.out.AttachmentStoragePort;
import com.taskflowpro.shared.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.InputStream;
import java.net.URI;

@Slf4j
@Component
@ConditionalOnProperty(name = "app.storage.type", havingValue = "s3")
public class S3StorageAdapter implements AttachmentStoragePort {

    private final S3Client s3;
    private final String bucket;

    public S3StorageAdapter(
            @Value("${app.storage.s3.bucket}") String bucket,
            @Value("${app.storage.s3.region:auto}") String region,
            @Value("${app.storage.s3.endpoint:}") String endpoint,
            @Value("${app.storage.s3.access-key}") String accessKey,
            @Value("${app.storage.s3.secret-key}") String secretKey) {
        this.bucket = bucket;

        var credentials = StaticCredentialsProvider.create(
                AwsBasicCredentials.create(accessKey, secretKey));

        var builder = S3Client.builder()
                .credentialsProvider(credentials)
                .region(Region.of(region));

        if (!endpoint.isBlank()) {
            builder.endpointOverride(URI.create(endpoint));
            builder.forcePathStyle(true);
        }

        this.s3 = builder.build();
    }

    @Override
    public String store(String storageKey, InputStream content, long sizeBytes, String mimeType) {
        try {
            s3.putObject(
                    PutObjectRequest.builder()
                            .bucket(bucket)
                            .key(storageKey)
                            .contentType(mimeType)
                            .contentLength(sizeBytes)
                            .build(),
                    RequestBody.fromInputStream(content, sizeBytes));
            log.debug("Arquivo armazenado no S3: bucket={}, key={}", bucket, storageKey);
            return storageKey;
        } catch (Exception e) {
            log.error("Erro ao armazenar arquivo no S3: key={}", storageKey, e);
            throw new BusinessException("Erro ao gravar arquivo no storage", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    public InputStream retrieve(String storageKey) {
        try {
            return s3.getObject(GetObjectRequest.builder()
                    .bucket(bucket)
                    .key(storageKey)
                    .build());
        } catch (Exception e) {
            log.error("Erro ao recuperar arquivo do S3: key={}", storageKey, e);
            throw new BusinessException("Arquivo não encontrado no storage", HttpStatus.NOT_FOUND);
        }
    }

    @Override
    public void delete(String storageKey) {
        try {
            s3.deleteObject(DeleteObjectRequest.builder()
                    .bucket(bucket)
                    .key(storageKey)
                    .build());
            log.debug("Arquivo excluído do S3: bucket={}, key={}", bucket, storageKey);
        } catch (Exception e) {
            log.error("Erro ao excluir arquivo do S3: key={}", storageKey, e);
            throw new BusinessException("Erro ao excluir arquivo do storage", HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}
