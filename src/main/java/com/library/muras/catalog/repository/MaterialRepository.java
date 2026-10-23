package com.library.muras.catalog.repository;

import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.enums.MaterialStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface MaterialRepository extends JpaRepository<Material, UUID> {
    boolean existsBySlug(String slug);
    Page<Material> findByMaterialStatusAndEnabledTrue(MaterialStatus status, Pageable pageable);
}
