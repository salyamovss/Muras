package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.requests.CategoryCreateRequest;
import com.library.muras.catalog.dto.response.CategoryResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface CategoryService {
    CategoryResponse createCategory(CategoryCreateRequest request);
    CategoryResponse getCategoryById(UUID categoryId);
    Page<CategoryResponse> getCategories(Pageable pageable);
    void deleteCategory(UUID categoryId);
}
