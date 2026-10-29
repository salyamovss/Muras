package com.library.muras.catalog.service.impl;

import com.library.muras.catalog.dto.requests.CategoryCreateRequest;
import com.library.muras.catalog.dto.response.CategoryResponse;
import com.library.muras.catalog.entity.Category;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.mapper.CategoryMapper;
import com.library.muras.catalog.repository.CategoryRepository;
import com.library.muras.catalog.repository.CategoryTranslationRepository;
import com.library.muras.catalog.repository.LanguageRepository;
import com.library.muras.catalog.service.CategoryService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {
    private final CategoryRepository categoryRepository;
    private final CategoryTranslationRepository translationRepository;
    private final LanguageRepository languageRepository;
    private final CategoryMapper categoryMapper;

    @Transactional
    @Override
    public CategoryResponse createCategory(CategoryCreateRequest request){
        boolean hasSlug = categoryRepository.existsBySlug(request.slug());
        if(hasSlug){throw new BadRequestException("Such Category already exists");}
        Category category = categoryMapper.toEntity(request);

        return null;
    }

    @Override
    public CategoryResponse getCategoryById(UUID categoryId) {
        return null;
    }

    @Override
    public Page<CategoryResponse> getCategories(Pageable pageable) {
        return null;
    }

    @Override
    public void deleteCategory(UUID categoryId) {

    }
}
