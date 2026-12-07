package com.library.muras.catalog.service.impl;

import com.library.muras.catalog.dto.response.CategoryResponse;
import com.library.muras.catalog.entity.Category;
import com.library.muras.catalog.exception.ErrorCode;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.repository.CategoryRepository;
import com.library.muras.catalog.service.CategoryCoverService;
import com.library.muras.catalog.service.CategoryService;
import com.library.muras.catalog.service.CoverImage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CategoryCoverServiceImpl implements CategoryCoverService {

    private final CategoryRepository categoryRepository;
    private final CategoryService categoryService;
    private final CoverImages coverImages;

    @Override
    @Transactional(readOnly = true)
    public CoverImage get(UUID categoryId) {
        Category category = find(categoryId);
        if (category.getCoverKey() == null || !category.isVisible()) {
            throw new NotFoundException(ErrorCode.PHOTO_NOT_FOUND, "Category has no cover");
        }
        return coverImages.read(category.getCoverKey());
    }

    @Override
    @Transactional
    public CategoryResponse upload(UUID categoryId, MultipartFile file) {
        Category category = find(categoryId);
        String key = coverImages.store("categories/" + category.getId(), file);
        return replace(category, key);
    }

    @Override
    @Transactional
    public CategoryResponse delete(UUID categoryId) {
        return replace(find(categoryId), null);
    }

    private CategoryResponse replace(Category category, String key) {
        String old = category.getCoverKey();
        category.setCoverKey(key);
        category.setCoverUpdatedAt(Instant.now());
        categoryRepository.save(category);
        coverImages.cleanUp(key, old);
        return categoryService.getById(category.getId());
    }

    private Category find(UUID id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.CATEGORY_NOT_FOUND, "Category not found: " + id));
    }
}
