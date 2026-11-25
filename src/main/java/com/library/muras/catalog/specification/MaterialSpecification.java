package com.library.muras.catalog.specification;

import com.library.muras.catalog.dto.requests.MaterialFilterRequest;
import com.library.muras.catalog.entity.*;
import com.library.muras.catalog.enums.MaterialStatus;
import jakarta.persistence.criteria.CommonAbstractCriteria;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.Locale;
import java.util.UUID;

public final class MaterialSpecification {

    // длинная строка поиска ничего не находит, но нагружает базу
    private static final int MAX_SEARCH_LENGTH = 200;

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
        String pattern = "%" + escapeLike(limitSearch(search).toLowerCase(Locale.ROOT)) + "%";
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

    // поиск только по названию в любой языковой версии
    public static Predicate titleContains(Expression<Material> material, String search,
                                          CommonAbstractCriteria query, CriteriaBuilder cb) {
        String pattern = "%" + escapeLike(limitSearch(search).toLowerCase(Locale.ROOT)) + "%";
        Subquery<Integer> sub = query.subquery(Integer.class);
        Root<MaterialTranslation> t = sub.from(MaterialTranslation.class);
        sub.select(cb.literal(1)).where(
                cb.equal(t.get(MaterialTranslation_.material), material),
                cb.like(cb.lower(t.get(MaterialTranslation_.title)), pattern, '\\'));
        return cb.exists(sub);
    }

    // сортировка по названию на выбранном языке; у материалов без названия на нём оно в конце.
    // В запросе на count сортировка не нужна
    public static Specification<Material> orderByTitle(String languageCode) {
        return (root, query, cb) -> {
            if (!Long.class.equals(query.getResultType()) && !long.class.equals(query.getResultType())) {
                Subquery<String> title = query.subquery(String.class);
                Root<MaterialTranslation> t = title.from(MaterialTranslation.class);
                title.select(cb.lower(t.get(MaterialTranslation_.title))).where(
                        cb.equal(t.get(MaterialTranslation_.material), root),
                        cb.equal(t.get(MaterialTranslation_.language).get(Language_.code), languageCode));
                query.orderBy(cb.asc(title), cb.asc(root.get(Material_.id)));
            }
            return cb.conjunction();
        };
    }

    public static Specification<Material> createdByOptional(UUID userId) {
        return userId == null ? Specification.unrestricted() : createdBy(userId);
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
    private static String limitSearch(String search) {
        String trimmed = search.trim();
        return trimmed.length() > MAX_SEARCH_LENGTH ? trimmed.substring(0, MAX_SEARCH_LENGTH) : trimmed;
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
