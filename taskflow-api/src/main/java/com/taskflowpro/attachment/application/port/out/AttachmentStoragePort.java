package com.taskflowpro.attachment.application.port.out;

import java.io.InputStream;

public interface AttachmentStoragePort {
    String store(String storageKey, InputStream content, long sizeBytes, String mimeType);
    InputStream retrieve(String storageKey);
    void delete(String storageKey);
}
