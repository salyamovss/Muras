package com.library.muras.catalog.service.impl;

import com.library.muras.catalog.dto.requests.MaterialTranslationCreateRequest;
import com.library.muras.catalog.dto.response.MaterialTranslationResponse;
import com.library.muras.catalog.entity.Language;
import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.entity.MaterialTranslation;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.mapper.MaterialTranslationMapper;
import com.library.muras.catalog.repository.LanguageRepository;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.MaterialTranslationRepository;
import com.library.muras.catalog.service.MaterialTranslationService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MaterialTranslationServiceImpl implements MaterialTranslationService {
    private final MaterialRepository materialRepository;
    private final LanguageRepository languageRepository;
    private final MaterialTranslationRepository translationRepository;
    private final MaterialTranslationMapper translationMapper;

    @Transactional
    @Override
    public MaterialTranslationResponse addTranslation(UUID materialId, MaterialTranslationCreateRequest request) {
        Material material = materialRepository.findById(materialId).orElseThrow(() -> new NotFoundException("Material Not Found: " + materialId));
        Language language = languageRepository.findById(request.getLanguageCode())
                .orElseThrow(() -> new NotFoundException("Language Code Not Found: " + request.getLanguageCode()));
        if (material.getOriginalLanguageCode().equals(request.getLanguageCode())) {
            throw new BadRequestException("Translation language matches the original one");
        }
        if (translationRepository.existsByMaterialIdAndLanguageCode(materialId, request.getLanguageCode())) {
            throw new BadRequestException("Translation language is already exists for that material");
        }
        MaterialTranslation materialTranslation = translationMapper.toEntity(request);
        materialTranslation.setMaterial(material);
        materialTranslation.setLanguage(language);
        materialTranslation.setCreatedAt(Instant.now());
        MaterialTranslation translationSaved = translationRepository.save(materialTranslation);
        return translationMapper.toResponse(translationSaved);
    }
}
