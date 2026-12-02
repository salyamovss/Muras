package com.library.muras.catalog.service.impl;

import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.service.CoverImage;
import com.library.muras.catalog.service.FileTypeDetector;
import com.library.muras.common.storage.FileStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.UUID;

// картинки справочников (обложки тем, фото стран) в хранилище файлов
@Slf4j
@Component
@RequiredArgsConstructor
public class CoverImages {

    private static final long MAX_BYTES = 5 * 1024 * 1024;
    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/png", "png", "image/jpeg", "jpg", "image/webp", "webp");

    private final FileStorage fileStorage;
    private final FileTypeDetector fileTypeDetector;

    public String store(String folder, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("File is empty");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BadRequestException("Image must be up to 5 MB");
        }
        String contentType = detect(file);
        String extension = EXTENSIONS.get(contentType);
        if (extension == null) {
            throw new BadRequestException("Image must be a PNG, JPG or WebP file");
        }

        String key = folder + "/cover-" + UUID.randomUUID() + "." + extension;
        try (InputStream in = file.getInputStream()) {
            fileStorage.put(key, in, file.getSize(), contentType);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read uploaded file", e);
        }
        return key;
    }

    public CoverImage read(String key) {
        try (InputStream in = fileStorage.get(key)) {
            return new CoverImage(in.readAllBytes(), contentTypeOf(key));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read image " + key, e);
        }
    }

    // старая картинка удаляется только после коммита, новая - если транзакция откатилась
    public void cleanUp(String added, String replaced) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            deleteQuietly(replaced);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                deleteQuietly(status == STATUS_COMMITTED ? replaced : added);
            }
        });
    }

    private String detect(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return fileTypeDetector.detect(in, file.getOriginalFilename());
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read uploaded file", e);
        }
    }

    private void deleteQuietly(String key) {
        if (key == null) {
            return;
        }
        try {
            fileStorage.delete(key);
        } catch (RuntimeException e) {
            log.warn("Cannot delete image {}", key, e);
        }
    }

    private static String contentTypeOf(String key) {
        String extension = key.substring(key.lastIndexOf('.') + 1);
        return EXTENSIONS.entrySet().stream()
                .filter(entry -> entry.getValue().equals(extension))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse("application/octet-stream");
    }
}
