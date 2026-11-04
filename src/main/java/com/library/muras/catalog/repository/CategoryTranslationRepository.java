package com.library.muras.catalog.repository;

import com.library.muras.catalog.entity.CategoryTranslation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface CategoryTranslationRepository extends JpaRepository<CategoryTranslation, UUID> {
    void deleteAllByCategory_Id(UUID categoryId);
}
