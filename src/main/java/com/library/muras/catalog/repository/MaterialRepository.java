package com.library.muras.catalog.repository;

import com.library.muras.catalog.entity.Material;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface MaterialRepository extends JpaRepository<Material, UUID> {
    boolean existsBySlug(String slug);
}
