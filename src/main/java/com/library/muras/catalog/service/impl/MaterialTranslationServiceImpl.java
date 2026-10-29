package com.library.muras.catalog.service.impl;

import com.library.muras.auth.entity.User;
import com.library.muras.catalog.dto.requests.MaterialTranslationCreateRequest;
import com.library.muras.catalog.dto.requests.MaterialTranslationUpdateRequest;
import com.library.muras.catalog.dto.response.MaterialTranslationResponse;
import com.library.muras.catalog.entity.Language;
import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.entity.MaterialTranslation;
import com.library.muras.catalog.enums.MaterialStatus;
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
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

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
        if(!material.isEnabled()){throw new NotFoundException("Material Not Found " + materialId);}
        Language language = languageRepository.findById(request.getLanguageCode())
                .orElseThrow(() -> new NotFoundException("Language Code Not Found: " + request.getLanguageCode()));
        if (material.getOriginalLanguageCode().equals(request.getLanguageCode())) {
            throw new BadRequestException("Translation language matches the original one");
        }
        if (translationRepository.existsByMaterialIdAndLanguageCode(materialId, request.getLanguageCode())) {
            throw new BadRequestException("Translation language is already exists for that material");
        }
        if(material.getMaterialStatus() != MaterialStatus.IN_REVIEW && material.getMaterialStatus() != MaterialStatus.DRAFT && material.getMaterialStatus() != MaterialStatus.CHANGES_REQUESTED){
            throw new BadRequestException("Adding Translation cannot be in that status "  + material.getMaterialStatus());
        }
        MaterialTranslation materialTranslation = translationMapper.toEntity(request);
        materialTranslation.setMaterial(material);
        materialTranslation.setLanguage(language);
        materialTranslation.setCreatedAt(Instant.now());
        MaterialTranslation translationSaved = translationRepository.save(materialTranslation);
        return translationMapper.toResponse(translationSaved);
    }
    @Transactional
    @Override
    public MaterialTranslationResponse updateTranslation(UUID materialId, MaterialTranslationUpdateRequest request, UUID translationId) {
        Material material = materialRepository.findById(materialId)
                .orElseThrow(() -> new NotFoundException("Material Not Found " + materialId));
        if(material.getMaterialStatus() != MaterialStatus.DRAFT && material.getMaterialStatus() != MaterialStatus.REJECTED && material.getMaterialStatus() != MaterialStatus.CHANGES_REQUESTED){
            throw new BadRequestException("Translation cannot be edited when material status: " + material.getMaterialStatus());
        }
        if(!material.isEnabled()){ throw new NotFoundException("Material Not Found " + materialId);}
        MaterialTranslation translation = translationRepository.findById(translationId)
                .orElseThrow(() -> new NotFoundException("Translation Not Found: " + translationId));
        if(!translation.getMaterial().getId().equals(materialId)){
            throw new BadRequestException("Incorrect translation");}
        translation.setTitle(request.title());
        translation.setDescription(request.description());
        MaterialTranslation saved = translationRepository.save(translation);
        return translationMapper.toResponse(saved);
    }

    @Override
    public List<MaterialTranslationResponse> getAllTranslations(UUID materialId) {
        Material material = materialRepository.findById(materialId)
                .orElseThrow(() -> new NotFoundException("Material Not Found " + materialId));
        if(!material.isEnabled()){ throw new NotFoundException("Material Not Found " + materialId);}
        List<MaterialTranslation> translations = translationRepository.findAllByMaterialId(materialId);
        if(translations.isEmpty()){throw new BadRequestException("No Available Translations fro that material " + materialId);}
        List<MaterialTranslationResponse> list = translations.stream()
                .map(m -> translationMapper.toResponse(m))
                .collect(Collectors.toList());
        return list;
    }

    @Override
    public MaterialTranslationResponse getTranslationById(UUID materialId, UUID translationId) {
        Material material = materialRepository.findById(materialId)
                .orElseThrow(() -> new NotFoundException("Material Not Found " + materialId));
        if (!material.isEnabled()) {
            throw new NotFoundException("Material Not Found " + materialId);
        }
        MaterialTranslation translation = translationRepository.findById(translationId)
                .orElseThrow(() -> new NotFoundException("Translation Mot Found " + translationId));
        if(!translation.getMaterial().getId().equals(materialId)){ throw new NotFoundException("Material Translation Not Found " + translationId);}

        return translationMapper.toResponse(translation);
    }
}
