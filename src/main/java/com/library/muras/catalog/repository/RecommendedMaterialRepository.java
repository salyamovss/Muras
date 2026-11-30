package com.library.muras.catalog.repository;

import com.library.muras.catalog.entity.RecommendedMaterial;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface RecommendedMaterialRepository extends JpaRepository<RecommendedMaterial, UUID> {

    @EntityGraph(attributePaths = "material")
    List<RecommendedMaterial> findAllByOrderByPositionAsc();

    @Modifying(flushAutomatically = true)
    @Query("delete from RecommendedMaterial")
    void deleteAllInBulk();
}
