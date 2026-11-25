package com.library.muras.catalog.service.impl;

import com.library.muras.catalog.dto.requests.CategoryCreateRequest;
import com.library.muras.catalog.dto.requests.CategoryTranslationCreateRequest;
import com.library.muras.catalog.dto.response.CategoryResponse;
import com.library.muras.catalog.entity.Category;
import com.library.muras.catalog.entity.CategoryTranslation;
import com.library.muras.catalog.entity.Language;
import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.ConflictException;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.mapper.CategoryMapper;
import com.library.muras.catalog.repository.CategoryRepository;
import com.library.muras.catalog.repository.CategoryTranslationRepository;
import com.library.muras.catalog.repository.LanguageRepository;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {
    private final CategoryRepository categoryRepository;
    private final CategoryTranslationRepository translationRepository;
    private final LanguageRepository languageRepository;
    private final CategoryMapper categoryMapper;
    private final MaterialRepository materialRepository;

    @Transactional
    @Override
    public CategoryResponse createCategory(CategoryCreateRequest request) {
        if (categoryRepository.existsBySlug(request.slug())) {
            throw new BadRequestException(
                    "Category with this slug already exists: " + request.slug()
            );
        }
        Category category = categoryMapper.toEntity(request);
        List<CategoryTranslation> translations = new ArrayList<>();
        Set<String> languageCodes = new HashSet<>();

        for (CategoryTranslationCreateRequest translationRequest : request.translations()) {
            String languageCode = translationRequest.languageCode();
            if (!languageCodes.add(languageCode)) {
                throw new BadRequestException(
                        "Duplicate language code: " + languageCode
                );
            }
            Language language = languageRepository.findById(languageCode)
                    .orElseThrow(() -> new NotFoundException(
                            "Language not found: " + languageCode
                    ));
            CategoryTranslation translation = new CategoryTranslation();

            translation.setCategory(category);
            translation.setLanguage(language);
            translation.setName(translationRequest.name());

            translations.add(translation);
        }
        Category savedCategory = categoryRepository.save(category);
        translations.forEach(translation ->
                translation.setCategory(savedCategory)
        );
        translationRepository.saveAll(translations);

        savedCategory.getTranslations().addAll(translations);
        return categoryMapper.toResponse(savedCategory);
    }

    // переводы грузятся лениво, а open-in-view выключен, поэтому нужна транзакция
    @Transactional(readOnly = true)
    @Override
    public CategoryResponse getCategoryById(UUID categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new NotFoundException("Category Not Found " + categoryId));
        if (category.getTranslations() == null) {
            throw new BadRequestException("Translations are null");
        }
        return categoryMapper.toResponse(category);
    }
    @Transactional(readOnly = true)
    @Override
    public Page<CategoryResponse> getCategories(int page, int size) {
        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.ASC, "slug")
        );
        Page<Category> categories = categoryRepository.findAll(pageable);
        Page<CategoryResponse> pages = categories.map(categoryMapper::toResponse);
        return pages;
    }

    @Transactional
    @Override
    public void deleteCategory(UUID categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new NotFoundException("Category Not Found " + categoryId));
        boolean hasCategory = materialRepository.existsByCategories_Id(categoryId);
        if (hasCategory) {
            throw new ConflictException("Category is in use");
        }
        translationRepository.deleteAllByCategory_Id(categoryId);
        categoryRepository.delete(category);
    }
}
