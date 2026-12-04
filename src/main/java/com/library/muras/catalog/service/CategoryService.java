package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.requests.CategorySaveRequest;
import com.library.muras.catalog.dto.response.CategoryResponse;
import com.library.muras.catalog.dto.response.PublicCategoryResponse;

import java.util.List;
import java.util.UUID;

public interface CategoryService {
    List<CategoryResponse> search(String search);
    CategoryResponse getById(UUID id);
    CategoryResponse create(CategorySaveRequest request);
    CategoryResponse update(UUID id, CategorySaveRequest request);
    CategoryResponse setVisible(UUID id, boolean visible);
    // withMaterials: удалить и все материалы этой записи навсегда (для тестовых данных)
    void delete(UUID id, boolean withMaterials);
    List<PublicCategoryResponse> getVisible();
}
