package com.library.muras.catalog.repository;

import com.library.muras.catalog.entity.MaterialFile;
import com.library.muras.catalog.enums.FileRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MaterialFileRepository extends JpaRepository<MaterialFile, UUID> {

    List<MaterialFile> findByMaterialIdOrderByCreatedAtAsc(UUID materialId);

    List<MaterialFile> findByMaterialIdAndFileRole(UUID materialId, FileRole fileRole);

    Optional<MaterialFile> findByIdAndMaterialId(UUID id, UUID materialId);
}
