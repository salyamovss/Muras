package com.library.muras.catalog.repository;

import com.library.muras.catalog.entity.MaterialTypeTranslation;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MaterialTypeTranslationRepository extends JpaRepository<MaterialTypeTranslation, UUID> {

    @EntityGraph(attributePaths = {"materialType", "language"})
    List<MaterialTypeTranslation> findAllBy();
}
