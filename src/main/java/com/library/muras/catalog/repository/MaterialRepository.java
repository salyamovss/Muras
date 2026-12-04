package com.library.muras.catalog.repository;

import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.enums.MaterialStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface MaterialRepository extends JpaRepository<Material, UUID>, JpaSpecificationExecutor<Material> {

    boolean existsBySlug(String slug);

    boolean existsByCategories_Id(UUID categoryId);

    boolean existsByOriginalLanguageCode(String originalLanguageCode);

    boolean existsByCountry_Id(UUID countryId);

    boolean existsByCountry_IdAndEnabledTrue(UUID countryId);

    boolean existsByCategories_IdAndEnabledTrue(UUID categoryId);

    // все материалы записи справочника, включая удалённые в корзину
    @Query("select m.id from Material m where m.country.id = :countryId")
    List<UUID> findIdsByCountryId(@Param("countryId") UUID countryId);

    @Query("select m.id from Material m join m.categories c where c.id = :categoryId")
    List<UUID> findIdsByCategoryId(@Param("categoryId") UUID categoryId);

    // счётчики для справочников, удалённые материалы не считаем
    @Query("select m.country.id as id, count(m) as total from Material m " +
            "where m.enabled = true and m.country is not null group by m.country.id")
    List<UsageCount<UUID>> countByCountry();

    @Query("select c.id as id, count(m) as total from Material m join m.categories c " +
            "where m.enabled = true group by c.id")
    List<UsageCount<UUID>> countByCategory();

    @Query("select m.originalLanguageCode as id, count(m) as total from Material m " +
            "where m.enabled = true group by m.originalLanguageCode")
    List<UsageCount<String>> countByOriginalLanguage();

    @Query("select m.materialType.code as id, count(m) as total from Material m " +
            "where m.enabled = true group by m.materialType.code")
    List<UsageCount<String>> countByMaterialType();

    long countByCountry_IdAndEnabledTrue(UUID countryId);

    long countByCategories_IdAndEnabledTrue(UUID categoryId);

    long countByOriginalLanguageCodeAndEnabledTrue(String originalLanguageCode);

    @Query("select m.materialStatus as status, count(m) as total from Material m " +
            "where m.enabled = true group by m.materialStatus")
    List<StatusCount> countByStatus();

    @Query("select m.materialStatus as status, count(m) as total from Material m " +
            "where m.enabled = true and m.createdBy.id = :userId group by m.materialStatus")
    List<StatusCount> countByStatusForUser(@Param("userId") UUID userId);

    Page<Material> findByMaterialStatusAndEnabledTrue(MaterialStatus status, Pageable pageable);

    // материал, не удалённый мягким удалением
    Optional<Material> findByIdAndEnabledTrue(UUID id);

    // публичная страница материала
    Optional<Material> findBySlugAndMaterialStatusInAndEnabledTrue(String slug, List<MaterialStatus> statuses);
}
