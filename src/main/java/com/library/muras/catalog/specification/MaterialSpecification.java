package com.library.muras.catalog.specification;

import com.library.muras.catalog.dto.requests.MaterialFilterRequest;
import com.library.muras.catalog.entity.*;
import com.library.muras.catalog.enums.FileRole;
import com.library.muras.catalog.enums.MaterialFormat;
import com.library.muras.catalog.enums.MaterialStatus;
import com.library.muras.catalog.search.SearchQuery;
import jakarta.persistence.criteria.CommonAbstractCriteria;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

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

    public static Specification<Material> hasMaterialTypeCodes(Collection<String> codes) {
        List<String> values = codes == null ? List.of() : codes.stream().filter(c -> c != null && !c.isBlank()).toList();
        if (values.isEmpty()) {
            return Specification.unrestricted();
        }
        // материал с файлами разных форматов (например, PDF и аудио) попадает в каждый из них
        Set<String> contentTypes = values.stream()
                .flatMap(code -> Arrays.stream(MaterialFormat.values()).filter(f -> f.name().equals(code)))
                .flatMap(format -> format.contentTypes().stream())
                .collect(Collectors.toSet());
        return (root, query, cb) -> {
            Predicate byMainType = root.join(Material_.materialType, JoinType.LEFT).get(MaterialType_.code).in(values);
            if (contentTypes.isEmpty()) {
                return byMainType;
            }
            Subquery<UUID> sub = query.subquery(UUID.class);
            Root<MaterialFile> file = sub.from(MaterialFile.class);
            sub.select(file.get(MaterialFile_.id))
                    .where(cb.equal(file.get(MaterialFile_.material), root),
                            cb.notEqual(file.get(MaterialFile_.fileRole), FileRole.COVER),
                            file.get(MaterialFile_.contentType).in(contentTypes));
            return cb.or(byMainType, cb.exists(sub));
        };
    }

    public static Specification<Material> hasCountryIds(Collection<UUID> countryIds) {
        if (countryIds == null || countryIds.isEmpty()) {
            return Specification.unrestricted();
        }
        return (root, query, cb) -> root.join(Material_.country).get(Country_.id).in(countryIds);
    }

    // через подзапрос, чтобы материал с двумя выбранными темами не повторялся в выдаче
    public static Specification<Material> hasCategoryIds(Collection<UUID> categoryIds) {
        if (categoryIds == null || categoryIds.isEmpty()) {
            return Specification.unrestricted();
        }
        return (root, query, cb) -> {
            Subquery<UUID> sub = query.subquery(UUID.class);
            Root<Material> material = sub.from(Material.class);
            sub.select(material.get(Material_.id))
                    .where(cb.equal(material.get(Material_.id), root.get(Material_.id)),
                            material.join(Material_.categories).get(Category_.id).in(categoryIds));
            return cb.exists(sub);
        };
    }

    public static Specification<Material> hasCategoryId(UUID categoryId) {
        if (categoryId == null) {
            return Specification.unrestricted();
        }
        return (root, query, cb) ->
                cb.equal(root.join(Material_.categories).get(Category_.id), categoryId);
    }

    // полнотекстовый поиск по индексу material_search: все языковые версии, оригинал,
    // авторы, ключевые слова, категории, страна, место и период. Слова ищутся по началу,
    // с учётом словоформ (ru, en) и небольших опечаток
    public static Specification<Material> matchesSearch(String search) {
        SearchQuery searchQuery = SearchQuery.parse(search);
        if (searchQuery.isEmpty()) {
            return Specification.unrestricted();
        }
        SearchQuery other = searchQuery.transliterated();
        return (root, query, cb) -> {
            Subquery<Integer> sub = query.subquery(Integer.class);
            Root<MaterialSearch> s = sub.from(MaterialSearch.class);
            Predicate matches = cb.isTrue(searchFunction("material_search_matches", Boolean.class, s, searchQuery, cb));
            if (!other.isEmpty()) {
                matches = cb.or(matches,
                        cb.isTrue(searchFunction("material_search_matches", Boolean.class, s, other, cb)));
            }
            sub.select(cb.literal(1)).where(
                    cb.equal(s.get(MaterialSearch_.materialId), root.get(Material_.id)), matches);
            return cb.exists(sub);
        };
    }

    // сначала самые подходящие, при равенстве свежие. В запросе на count сортировка не нужна
    public static Specification<Material> orderByRelevance(String search, String dateProperty) {
        SearchQuery searchQuery = SearchQuery.parse(search);
        return (root, query, cb) -> {
            if (!isCountQuery(query.getResultType())) {
                Order byDate = cb.desc(root.get(dateProperty));
                Order byId = cb.asc(root.get(Material_.id));
                if (searchQuery.isEmpty()) {
                    query.orderBy(byDate, byId);
                } else {
                    Subquery<Float> rank = query.subquery(Float.class);
                    Root<MaterialSearch> s = rank.from(MaterialSearch.class);
                    Expression<Float> score = searchFunction("material_search_rank", Float.class, s, searchQuery, cb);
                    SearchQuery other = searchQuery.transliterated();
                    if (!other.isEmpty()) {
                        // совпадения в алфавите запроса важнее совпадений после транслитерации
                        score = cb.sum(score, cb.prod(
                                searchFunction("material_search_rank", Float.class, s, other, cb), 0.5f));
                    }
                    rank.select(score)
                            .where(cb.equal(s.get(MaterialSearch_.materialId), root.get(Material_.id)));
                    query.orderBy(cb.desc(rank), byDate, byId);
                }
            }
            return cb.conjunction();
        };
    }

    private static <T> Expression<T> searchFunction(String name, Class<T> type, Root<MaterialSearch> s,
                                                    SearchQuery searchQuery, CriteriaBuilder cb) {
        return cb.function(name, type,
                s.get(MaterialSearch_.document),
                s.get(MaterialSearch_.content),
                cb.literal(searchQuery.prefixQuery()),
                cb.literal(searchQuery.text()));
    }

    private static boolean isCountQuery(Class<?> resultType) {
        return Long.class.equals(resultType) || long.class.equals(resultType);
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
            if (!isCountQuery(query.getResultType())) {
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
                .and(hasMaterialTypeCodes(filters.getMaterialTypeCode()))
                .and(hasCountryIds(filters.getCountryId()))
                .and(hasCategoryIds(filters.getCategoryId()))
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
