package com.library.muras.catalog.specification;

import com.library.muras.catalog.dto.requests.MaterialFilterRequest;
import com.library.muras.catalog.entity.*;
import com.library.muras.catalog.enums.MaterialStatus;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.Locale;
import java.util.UUID;

public final class MaterialSpecification {

    private MaterialSpecification() {
    }

    // ---------- условия доступа (для каждого списка своё) ----------

    public static Specification<Material> isEnabled() {
        return (root, query, cb) -> cb.isTrue(root.get(Material_.enabled));
    }

    public static Specification<Material> isPublished() {
        return (root, query, cb) -> cb.and(
                root.get(Material_.materialStatus).in(MaterialStatus.PUBLISHED, MaterialStatus.DELETE_REQUESTED),
                cb.isTrue(root.get(Material_.enabled))
        );
    }

    public static Specification<Material> createdBy(UUID userId) {
        return (root, query, cb) -> cb.equal(root.get(Material_.createdBy).get("id"), userId);
    }

    public static Specification<Material> hasStatus(MaterialStatus status) {
        if (status == null) {
            return Specification.unrestricted();
        }
        return (root, query, cb) -> cb.equal(root.get(Material_.materialStatus), status);
    }

    // ---------- пользовательские фильтры ----------

    public static Specification<Material> hasMaterialTypeCode(String code) {
        if (code == null || code.isBlank()) {
            return Specification.unrestricted();
        }
        return (root, query, cb) ->
                cb.equal(root.join(Material_.materialType).get(MaterialType_.code), code);
    }

    public static Specification<Material> hasCountryId(UUID countryId) {
        if (countryId == null) {
            return Specification.unrestricted();
        }
        return (root, query, cb) ->
                cb.equal(root.join(Material_.country).get(Country_.id), countryId);
    }

    public static Specification<Material> hasCategoryId(UUID categoryId) {
        if (categoryId == null) {
            return Specification.unrestricted();
        }
        return (root, query, cb) ->
                cb.equal(root.join(Material_.categories).get(Category_.id), categoryId);
    }

    // переводов у материала несколько, поэтому ищем через EXISTS (JOIN дал бы дубли строк)
    public static Specification<Material> matchesSearch(String search) {
        if (search == null || search.isBlank()) {
            return Specification.unrestricted();
        }
        String pattern = "%" + escapeLike(search.trim().toLowerCase(Locale.ROOT)) + "%";
        return (root, query, cb) -> {
            Subquery<Integer> sub = query.subquery(Integer.class);
            Root<MaterialTranslation> t = sub.from(MaterialTranslation.class);
            sub.select(cb.literal(1)).where(
                    cb.equal(t.get(MaterialTranslation_.material), root),
                    cb.or(
                            cb.like(cb.lower(t.get(MaterialTranslation_.title)), pattern, '\\'),
                            cb.like(cb.lower(t.get(MaterialTranslation_.keywords)), pattern, '\\'),
                            cb.like(cb.lower(t.get(MaterialTranslation_.authorName)), pattern, '\\')
                    )
            );
            return cb.or(
                    cb.exists(sub),
                    cb.like(cb.lower(root.get(Material_.yearOrPeriod)), pattern, '\\')
            );
        };
    }

    // общие фильтры из запроса (без прав доступа и статуса)
    public static Specification<Material> withFilters(MaterialFilterRequest filters) {
        Specification<Material> spec = Specification.unrestricted();
        if (filters == null) {
            return spec;
        }
        return spec
                .and(hasMaterialTypeCode(filters.getMaterialTypeCode()))
                .and(hasCountryId(filters.getCountryId()))
                .and(hasCategoryId(filters.getCategoryId()))
                .and(matchesSearch(filters.getSearch()));
    }

    // символы % и _ в поиске должны искаться как обычные
    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
