package com.library.muras.catalog.service.impl;

import com.library.muras.catalog.dto.requests.OriginalLanguageCreateRequest;
import com.library.muras.catalog.dto.requests.OriginalLanguageUpdateRequest;
import com.library.muras.catalog.dto.response.OriginalLanguageResponse;
import com.library.muras.catalog.entity.OriginalLanguage;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.ConflictException;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.OriginalLanguageRepository;
import com.library.muras.catalog.service.OriginalLanguageService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class OriginalLanguageServiceImpl implements OriginalLanguageService {
    private final OriginalLanguageRepository originalLanguageRepository;
    private final MaterialRepository materialRepository;

    @Transactional(readOnly = true)
    @Override
    public List<OriginalLanguageResponse> getAll() {
        return originalLanguageRepository.findAll(Sort.by("name")).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    @Override
    public OriginalLanguageResponse create(OriginalLanguageCreateRequest request) {
        String code = request.code();
        if (originalLanguageRepository.existsById(code)) {
            throw new ConflictException("Original language already exists: " + code);
        }
        OriginalLanguage saved = originalLanguageRepository.save(
                new OriginalLanguage(code, request.name().trim()));
        return toResponse(saved);
    }

    @Transactional
    @Override
    public OriginalLanguageResponse update(String code, OriginalLanguageUpdateRequest request) {
        OriginalLanguage language = find(code);
        language.setName(request.name().trim());
        return toResponse(originalLanguageRepository.save(language));
    }

    @Transactional
    @Override
    public void delete(String code) {
        if (OriginalLanguageService.isMain(code)) {
            throw new BadRequestException("Main language cannot be deleted: " + code);
        }
        OriginalLanguage language = find(code);
        if (materialRepository.existsByOriginalLanguageCode(code)) {
            throw new ConflictException("Original language is in use: " + code);
        }
        originalLanguageRepository.delete(language);
    }

    private OriginalLanguage find(String code) {
        return originalLanguageRepository.findById(code)
                .orElseThrow(() -> new NotFoundException("Original language not found: " + code));
    }

    private OriginalLanguageResponse toResponse(OriginalLanguage language) {
        return new OriginalLanguageResponse(
                language.getCode(), language.getName(), OriginalLanguageService.isMain(language.getCode()));
    }
}
