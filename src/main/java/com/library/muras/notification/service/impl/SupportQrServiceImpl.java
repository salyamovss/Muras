package com.library.muras.notification.service.impl;

import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.ErrorCode;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.service.FileTypeDetector;
import com.library.muras.common.storage.FileStorage;
import com.library.muras.notification.dto.response.SupportPageResponse;
import com.library.muras.notification.entity.SiteSetting;
import com.library.muras.notification.repository.SiteSettingRepository;
import com.library.muras.notification.service.SupportQrService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

// QR-код для пожертвований на странице «Поддержать проект». Картинка лежит в хранилище файлов,
// а её ключ и тип - в site_settings
@Slf4j
@Service
@RequiredArgsConstructor
public class SupportQrServiceImpl implements SupportQrService {

    private static final long MAX_BYTES = 2 * 1024 * 1024;
    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/png", "png", "image/jpeg", "jpg", "image/webp", "webp");

    private final SiteSettingRepository settingRepository;
    private final FileStorage fileStorage;
    private final FileTypeDetector fileTypeDetector;

    @Override
    @Transactional(readOnly = true)
    public SupportPageResponse getPage() {
        return settingRepository.findById(SiteSetting.SUPPORT_QR)
                .filter(setting -> setting.getValue() != null)
                .map(setting -> new SupportPageResponse(setting.getUpdatedAt().toEpochMilli()))
                .orElse(new SupportPageResponse(null));
    }

    @Override
    @Transactional(readOnly = true)
    public QrImage getQr() {
        SiteSetting setting = settingRepository.findById(SiteSetting.SUPPORT_QR)
                .filter(s -> s.getValue() != null)
                .orElseThrow(() -> new NotFoundException(ErrorCode.PHOTO_NOT_FOUND, "QR code is not uploaded"));
        String key = setting.getValue();
        String type = contentTypeOf(key);
        try (InputStream in = fileStorage.get(key)) {
            return new QrImage(in.readAllBytes(), type);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read QR code", e);
        }
    }

    @Override
    @Transactional
    public SupportPageResponse upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException(ErrorCode.FILE_EMPTY, "File is empty");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BadRequestException(ErrorCode.IMAGE_TOO_LARGE, "QR code image must be up to 2 MB", Map.of("maxMb", 2));
        }
        String contentType = detect(file);
        String extension = EXTENSIONS.get(contentType);
        if (extension == null) {
            throw new BadRequestException(ErrorCode.IMAGE_TYPE_UNSUPPORTED, "QR code must be a PNG, JPG or WebP image",
                    Map.of("formats", "PNG, JPG, WebP"));
        }

        String key = "site/support-qr-" + UUID.randomUUID() + "." + extension;
        try (InputStream in = file.getInputStream()) {
            fileStorage.put(key, in, file.getSize(), contentType);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read uploaded file", e);
        }

        SiteSetting setting = settingRepository.findById(SiteSetting.SUPPORT_QR)
                .orElseGet(() -> new SiteSetting(SiteSetting.SUPPORT_QR));
        String old = setting.getValue();
        setting.setValue(key);
        setting.setUpdatedAt(Instant.now());
        settingRepository.save(setting);

        afterCompletion(key, old);
        return new SupportPageResponse(setting.getUpdatedAt().toEpochMilli());
    }

    @Override
    @Transactional
    public SupportPageResponse delete() {
        settingRepository.findById(SiteSetting.SUPPORT_QR).ifPresent(setting -> {
            String old = setting.getValue();
            setting.setValue(null);
            setting.setUpdatedAt(Instant.now());
            settingRepository.save(setting);
            afterCompletion(null, old);
        });
        return new SupportPageResponse(null);
    }

    private String detect(MultipartFile file) {
        try (InputStream in = file.getInputStream()) {
            return fileTypeDetector.detect(in, file.getOriginalFilename());
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read uploaded file", e);
        }
    }

    // старая картинка удаляется только после коммита, новая - если транзакция откатилась
    private void afterCompletion(String added, String replaced) {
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

    private void deleteQuietly(String key) {
        if (key == null) {
            return;
        }
        try {
            fileStorage.delete(key);
        } catch (RuntimeException e) {
            log.warn("Cannot delete old QR code {}", key, e);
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
