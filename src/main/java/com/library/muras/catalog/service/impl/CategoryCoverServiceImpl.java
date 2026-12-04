package com.library.muras.catalog.service.impl;

import com.library.muras.catalog.dto.response.CategoryResponse;
import com.library.muras.catalog.entity.Category;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.ErrorCode;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.repository.CategoryRepository;
import com.library.muras.catalog.service.CategoryCoverService;
import com.library.muras.catalog.service.CategoryService;
import com.library.muras.catalog.service.FileTypeDetector;
import com.library.muras.common.storage.FileStorage;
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

@Slf4j
@Service
@RequiredArgsConstructor
public class CategoryCoverServiceImpl implements CategoryCoverService {

    private static final long MAX_BYTES = 5 * 1024 * 1024;
    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/png", "png", "image/jpeg", "jpg", "image/webp", "webp");

    private final CategoryRepository categoryRepository;
    private final CategoryService categoryService;
    private final FileStorage fileStorage;
    private final FileTypeDetector fileTypeDetector;

    @Override
    @Transactional(readOnly = true)
    public CoverImage get(UUID categoryId) {
        Category category = find(categoryId);
        if (category.getCoverKey() == null || !category.isVisible()) {
            throw new NotFoundException("Category has no cover");
        }
        try (InputStream in = fileStorage.get(category.getCoverKey())) {
            return new CoverImage(in.readAllBytes(), contentTypeOf(category.getCoverKey()));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read category cover", e);
        }
    }

    @Override
    @Transactional
    public CategoryResponse upload(UUID categoryId, MultipartFile file) {
        Category category = find(categoryId);
        if (file == null || file.isEmpty()) {
            throw new BadRequestException(ErrorCode.FILE_EMPTY, "File is empty");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BadRequestException(ErrorCode.IMAGE_TOO_LARGE, "Cover image must be up to 5 MB", Map.of("maxMb", 5));
        }
        String extension = EXTENSIONS.get(detect(file));
        if (extension == null) {
            throw new BadRequestException(ErrorCode.IMAGE_TYPE_UNSUPPORTED, "Cover must be a PNG, JPG or WebP image",
                    Map.of("formats", "PNG, JPG, WebP"));
        }

        String key = "categories/" + category.getId() + "/cover-" + UUID.randomUUID() + "." + extension;
        try (InputStream in = file.getInputStream()) {
            fileStorage.put(key, in, file.getSize(), "image/" + (extension.equals("jpg") ? "jpeg" : extension));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read uploaded file", e);
        }

        String old = category.getCoverKey();
        category.setCoverKey(key);
        category.setCoverUpdatedAt(Instant.now());
        categoryRepository.save(category);
        afterCompletion(key, old);
        return categoryService.getById(categoryId);
    }

    @Override
    @Transactional
    public CategoryResponse delete(UUID categoryId) {
        Category category = find(categoryId);
        String old = category.getCoverKey();
        category.setCoverKey(null);
        category.setCoverUpdatedAt(Instant.now());
        categoryRepository.save(category);
        afterCompletion(null, old);
        return categoryService.getById(categoryId);
    }

    private Category find(UUID id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Category not found: " + id));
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
            log.warn("Cannot delete category cover {}", key, e);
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
