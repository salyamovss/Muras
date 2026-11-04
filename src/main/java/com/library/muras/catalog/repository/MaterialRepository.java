package com.library.muras.catalog.repository;

import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.enums.MaterialStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.UUID;

public interface MaterialRepository extends JpaRepository<Material, UUID>, JpaSpecificationExecutor<Material> {
    boolean existsBySlug(String slug);
    Page<Material> findByMaterialStatusAndEnabledTrue(MaterialStatus status, Pageable pageable);
    boolean existsByCategories_Id(UUID categoryId);
}
