package com.library.muras.catalog.service.impl;

import com.library.muras.catalog.dto.requests.MaterialCreateRequest;
import com.library.muras.catalog.dto.requests.MaterialTranslationCreateRequest;
import com.library.muras.catalog.dto.response.MaterialResponse;
import com.library.muras.catalog.entity.*;
import com.library.muras.catalog.enums.AccessType;
import com.library.muras.catalog.enums.MaterialStatus;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.mapper.MaterialMapper;
import com.library.muras.catalog.mapper.MaterialTranslationMapper;
import com.library.muras.catalog.repository.*;
import com.library.muras.catalog.service.MaterialService;
import com.library.muras.catalog.service.SlugService;
import com.library.muras.common.util.EntityUtils;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MaterialServiceImpl implements MaterialService {
    private final MaterialRepository materialRepository;
    private final CategoryRepository categoryRepository;
    private final AuthorRepository authorRepository;
    private final MaterialTranslationRepository materialTranslationRepository;
    private final LanguageRepository languageRepository;
    private final MaterialTypeRepository materialTypeRepository;
    private final MaterialTranslationMapper materialTranslationMapper;
    private final MaterialMapper materialMapper;
    private final CountryRepository countryRepository;
    private final SlugService slugService;

    @Transactional
    @Override
    public MaterialResponse createMaterial(MaterialCreateRequest request){
        MaterialType materialType = materialTypeRepository.findById(request.getMaterialTypeId())
                .orElseThrow(() -> new NotFoundException("Material Type Not Found " + request.getMaterialTypeId()));
        Country country = countryRepository.findById(request.getCountryId())
                .orElseThrow(() -> new NotFoundException("Country not found: " + request.getCountryId()));
        Set<Category> categories = EntityUtils.findAllByIdsOrThrow(
                request.getCategoryIds(),
                categoryRepository::findAllById,
                Category::getId,
                "Categories"
        );

        Set<Author> authors = EntityUtils.findAllByIdsOrThrow(
                request.getAuthorIds(),
                authorRepository::findAllById,
                Author::getId,
                "Authors"
        );

        Material material = materialMapper.toEntity(request);
        material.setMaterialType(materialType);
        material.setMaterialStatus(MaterialStatus.DRAFT);
        material.setCategories(categories);
        material.setAuthors(authors);
        material.setCountry(country);
        material.setCreatedAt(Instant.now());
        Material savedMaterial = materialRepository.save(material);
        return materialMapper.toResponse(savedMaterial);
    }

}
