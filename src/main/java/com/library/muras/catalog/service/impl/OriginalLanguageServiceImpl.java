package com.library.muras.catalog.service.impl;

import com.library.muras.auth.service.impl.CurrentUserService;
import com.library.muras.catalog.dto.requests.OriginalLanguageCreateRequest;
import com.library.muras.catalog.dto.requests.OriginalLanguageRequest;
import com.library.muras.catalog.dto.requests.OriginalLanguageUpdateRequest;
import com.library.muras.catalog.dto.response.OriginalLanguageResponse;
import com.library.muras.catalog.dto.response.PublicReferenceResponse;
import com.library.muras.catalog.entity.OriginalLanguage;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.ConflictException;
import com.library.muras.catalog.exception.ErrorCode;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.OriginalLanguageRepository;
import com.library.muras.catalog.repository.UsageCount;
import com.library.muras.catalog.service.OriginalLanguageService;
import com.library.muras.common.TextUtils;
import com.library.muras.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class OriginalLanguageServiceImpl implements OriginalLanguageService {
    private final OriginalLanguageRepository originalLanguageRepository;
    private final MaterialRepository materialRepository;
    private final CurrentUserService currentUserService;
    private final NotificationService notificationService;

    @Transactional(readOnly = true)
    @Override
    public List<OriginalLanguageResponse> search(String search) {
        Map<String, Long> counts = UsageCount.toMap(materialRepository.countByOriginalLanguage());
        return originalLanguageRepository.search(TextUtils.containsPattern(search)).stream()
                .map(language -> toResponse(language, counts.getOrDefault(language.getCode(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    @Override
    public OriginalLanguageResponse getByCode(String code) {
        return toResponse(find(code));
    }

    @Transactional
    @Override
    public OriginalLanguageResponse create(OriginalLanguageCreateRequest request) {
        String code = request.code();
        if (originalLanguageRepository.existsById(code)) {
            throw new ConflictException(ErrorCode.ORIGINAL_LANGUAGE_EXISTS, "Original language already exists: " + code,
                    Map.of("code", code));
        }
        OriginalLanguage language = new OriginalLanguage(code, TextUtils.trimValues(request.names()));
        language.setVisible(request.visible() == null || request.visible());
        return toResponse(originalLanguageRepository.save(language), 0);
    }

    @Transactional
    @Override
    public OriginalLanguageResponse update(String code, OriginalLanguageUpdateRequest request) {
        OriginalLanguage language = find(code);
        if (request.code() != null && !request.code().equals(code)) {
            language = changeCode(language, request.code());
        }
        language.getNames().clear();
        language.getNames().putAll(TextUtils.trimValues(request.names()));
        if (request.visible() != null) {
            language.setVisible(request.visible());
        }
        return toResponse(originalLanguageRepository.save(language));
    }

    // код - первичный ключ: заводим язык с новым кодом, переносим материалы и удаляем старый
    private OriginalLanguage changeCode(OriginalLanguage old, String code) {
        if (OriginalLanguageService.isMain(old.getCode()) || OriginalLanguageService.isMain(code)) {
            throw new BadRequestException(ErrorCode.MAIN_LANGUAGE_CHANGE,
                    "Code of a main language cannot be changed: " + old.getCode());
        }
        if (originalLanguageRepository.existsById(code)) {
            throw new ConflictException(ErrorCode.ORIGINAL_LANGUAGE_EXISTS, "Original language already exists: " + code,
                    Map.of("code", code));
        }
        OriginalLanguage renamed = new OriginalLanguage(code, Map.copyOf(old.getNames()));
        renamed.setVisible(old.isVisible());
        originalLanguageRepository.saveAndFlush(renamed);
        materialRepository.changeOriginalLanguageCode(old.getCode(), code);
        originalLanguageRepository.delete(old);
        originalLanguageRepository.flush();
        return renamed;
    }

    @Transactional
    @Override
    public OriginalLanguageResponse setVisible(String code, boolean visible) {
        OriginalLanguage language = find(code);
        language.setVisible(visible);
        return toResponse(originalLanguageRepository.save(language));
    }

    @Transactional
    @Override
    public void delete(String code) {
        if (OriginalLanguageService.isMain(code)) {
            throw new BadRequestException(ErrorCode.MAIN_LANGUAGE_DELETE, "Main language cannot be deleted: " + code);
        }
        OriginalLanguage language = find(code);
        if (materialRepository.existsByOriginalLanguageCode(code)) {
            throw new ConflictException(ErrorCode.ORIGINAL_LANGUAGE_IN_USE, "Original language is in use: " + code,
                    Map.of("code", code));
        }
        originalLanguageRepository.delete(language);
    }

    @Override
    public void requestLanguage(OriginalLanguageRequest request) {
        if (request.code() != null && originalLanguageRepository.existsById(request.code())) {
            throw new ConflictException(ErrorCode.ORIGINAL_LANGUAGE_EXISTS,
                    "Original language already exists: " + request.code(), Map.of("code", request.code()));
        }
        notificationService.notifyOriginalLanguageRequested(currentUserService.getCurrentUser(),
                request.name().trim(), request.code(), blankToNull(request.comment()));
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    @Transactional(readOnly = true)
    @Override
    public List<PublicReferenceResponse> getVisible() {
        return originalLanguageRepository.findByVisibleTrueOrderByCode().stream()
                .map(l -> new PublicReferenceResponse(l.getCode(), Map.copyOf(l.getNames())))
                .toList();
    }

    private OriginalLanguage find(String code) {
        return originalLanguageRepository.findById(code)
                .orElseThrow(() -> new NotFoundException(ErrorCode.LANGUAGE_NOT_FOUND, "Original language not found: " + code));
    }

    private OriginalLanguageResponse toResponse(OriginalLanguage language) {
        return toResponse(language, materialRepository.countByOriginalLanguageCodeAndEnabledTrue(language.getCode()));
    }

    private OriginalLanguageResponse toResponse(OriginalLanguage language, long materialsCount) {
        return new OriginalLanguageResponse(language.getCode(), Map.copyOf(language.getNames()),
                OriginalLanguageService.isMain(language.getCode()), language.isVisible(), materialsCount);
    }
}
