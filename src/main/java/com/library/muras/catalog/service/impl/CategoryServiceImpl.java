package com.library.muras.catalog.service.impl;

import com.library.muras.catalog.dto.requests.CategorySaveRequest;
import com.library.muras.catalog.dto.response.CategoryResponse;
import com.library.muras.catalog.dto.response.PublicCategoryResponse;
import com.library.muras.catalog.entity.Category;
import com.library.muras.catalog.exception.ConflictException;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.repository.CategoryRepository;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.UsageCount;
import com.library.muras.catalog.service.CategoryService;
import com.library.muras.common.TextUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {
    private final CategoryRepository categoryRepository;
    private final MaterialRepository materialRepository;

    @Transactional(readOnly = true)
    @Override
    public List<CategoryResponse> search(String search) {
        Map<UUID, Long> counts = UsageCount.toMap(materialRepository.countByCategory());
        return categoryRepository.search(TextUtils.containsPattern(search)).stream()
                .map(category -> toResponse(category, counts.getOrDefault(category.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    @Override
    public CategoryResponse getById(UUID id) {
        return toResponse(find(id));
    }

    @Transactional
    @Override
    public CategoryResponse create(CategorySaveRequest request) {
        if (categoryRepository.existsBySlug(request.slug())) {
            throw new ConflictException("Category already exists: " + request.slug());
        }
        Category category = new Category();
        category.setSlug(request.slug());
        category.setNames(TextUtils.trimValues(request.names()));
        category.setVisible(request.visible() == null || request.visible());
        return toResponse(categoryRepository.save(category), 0);
    }

    @Transactional
    @Override
    public CategoryResponse update(UUID id, CategorySaveRequest request) {
        Category category = find(id);
        if (categoryRepository.existsBySlugAndIdNot(request.slug(), id)) {
            throw new ConflictException("Category already exists: " + request.slug());
        }
        category.setSlug(request.slug());
        category.getNames().clear();
        category.getNames().putAll(TextUtils.trimValues(request.names()));
        if (request.visible() != null) {
            category.setVisible(request.visible());
        }
        return toResponse(categoryRepository.save(category));
    }

    @Transactional
    @Override
    public CategoryResponse setVisible(UUID id, boolean visible) {
        Category category = find(id);
        category.setVisible(visible);
        return toResponse(categoryRepository.save(category));
    }

    @Transactional
    @Override
    public void delete(UUID id) {
        Category category = find(id);
        if (materialRepository.existsByCategories_Id(id)) {
            throw new ConflictException("Category is in use: " + category.getSlug());
        }
        categoryRepository.delete(category);
    }

    @Transactional(readOnly = true)
    @Override
    public List<PublicCategoryResponse> getVisible() {
        return categoryRepository.findByVisibleTrueOrderBySlug().stream()
                .map(c -> new PublicCategoryResponse(c.getId(), c.getSlug(), Map.copyOf(c.getNames())))
                .toList();
    }

    private Category find(UUID id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Category not found: " + id));
    }

    private CategoryResponse toResponse(Category category) {
        return toResponse(category, materialRepository.countByCategories_IdAndEnabledTrue(category.getId()));
    }

    private CategoryResponse toResponse(Category category, long materialsCount) {
        return new CategoryResponse(category.getId(), category.getSlug(), Map.copyOf(category.getNames()),
                category.isVisible(), materialsCount);
    }
}
