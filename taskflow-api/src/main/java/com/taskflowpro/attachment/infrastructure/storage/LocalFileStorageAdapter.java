package com.taskflowpro.attachment.infrastructure.storage;

import com.taskflowpro.attachment.application.port.out.AttachmentStoragePort;
import com.taskflowpro.shared.config.AppProperties;
import com.taskflowpro.shared.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.storage.type", havingValue = "local", matchIfMissing = true)
public class LocalFileStorageAdapter implements AttachmentStoragePort {

    private final AppProperties appProperties;

    @Override
    public String store(String storageKey, InputStream content, long sizeBytes, String mimeType) {
        Path target = resolveAndCreateDirs(storageKey);
        try {
            Files.copy(content, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new BusinessException("Erro ao gravar arquivo: " + e.getMessage(),
                HttpStatus.INTERNAL_SERVER_ERROR);
        }
        return storageKey;
    }

    @Override
    public InputStream retrieve(String storageKey) {
        Path file = resolvePath(storageKey);
        if (!Files.exists(file)) {
            throw new BusinessException("Arquivo não encontrado no storage", HttpStatus.NOT_FOUND);
        }
        try {
            return Files.newInputStream(file);
        } catch (IOException e) {
            throw new BusinessException("Erro ao ler arquivo: " + e.getMessage(),
                HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    public void delete(String storageKey) {
        Path file = resolvePath(storageKey);
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            throw new BusinessException("Erro ao excluir arquivo: " + e.getMessage(),
                HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private Path resolvePath(String storageKey) {
        String base = appProperties.getStorage().getLocation();
        return Paths.get(base).resolve(storageKey).normalize();
    }

    private Path resolveAndCreateDirs(String storageKey) {
        Path target = resolvePath(storageKey);
        Path parent = target.getParent();
        if (parent == null) {
            throw new BusinessException("Caminho de storage inválido: sem diretório pai",
                HttpStatus.INTERNAL_SERVER_ERROR);
        }
        try {
            Files.createDirectories(parent);
        } catch (IOException e) {
            throw new BusinessException("Erro ao criar diretório de storage: " + e.getMessage(),
                HttpStatus.INTERNAL_SERVER_ERROR);
        }
        return target;
    }
}
