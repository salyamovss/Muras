package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.response.CategoryResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

// обложка темы для карусели на главной
public interface CategoryCoverService {

    CoverImage get(UUID categoryId);

    CategoryResponse upload(UUID categoryId, MultipartFile file);

    CategoryResponse delete(UUID categoryId);

    record CoverImage(byte[] content, String contentType) {
    }
}
