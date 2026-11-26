package com.library.muras.catalog.repository;

import com.library.muras.catalog.entity.MaterialFile;
import com.library.muras.catalog.enums.FileRole;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MaterialFileRepository extends JpaRepository<MaterialFile, UUID> {

    List<MaterialFile> findByMaterialIdOrderByCreatedAtAsc(UUID materialId);

    List<MaterialFile> findByMaterialIdAndFileRole(UUID materialId, FileRole fileRole);

    Optional<MaterialFile> findByIdAndMaterialId(UUID id, UUID materialId);

    @Query("select f.contentType as contentType, coalesce(sum(f.sizeBytes), 0) as bytes, count(f) as total " +
            "from MaterialFile f group by f.contentType")
    List<ContentTypeUsage> sumByContentType();

    @Query("select coalesce(sum(f.sizeBytes), 0) from MaterialFile f where f.material.enabled = false")
    long sumOfDeletedMaterials();

    @Query("select f from MaterialFile f join fetch f.material order by f.sizeBytes desc")
    List<MaterialFile> findLargest(Pageable pageable);
}
