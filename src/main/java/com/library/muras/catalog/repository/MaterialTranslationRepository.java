package com.library.muras.catalog.repository;

import com.library.muras.catalog.entity.MaterialTranslation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MaterialTranslationRepository extends JpaRepository<MaterialTranslation, UUID> {
    boolean existsByMaterialIdAndLanguageCode(UUID materialId, String languageCode);
    List<MaterialTranslation> findAllByMaterialId(UUID materialId);
    MaterialTranslation findByMaterialId(UUID materialId);
}
