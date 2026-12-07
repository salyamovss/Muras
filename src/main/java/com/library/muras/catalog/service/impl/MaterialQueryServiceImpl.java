package com.library.muras.catalog.service.impl;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.dal.enums.Role;
import com.library.muras.auth.service.impl.CurrentUserService;
import com.library.muras.catalog.dto.requests.MaterialFilterRequest;
import com.library.muras.catalog.dto.response.MaterialResponse;
import com.library.muras.catalog.dto.response.MaterialStatsResponse;
import com.library.muras.catalog.dto.response.PublicMaterialResponse;
import com.library.muras.catalog.dto.response.SearchMatch;
import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.enums.MaterialSort;
import com.library.muras.catalog.enums.MaterialStatus;
import com.library.muras.catalog.exception.ErrorCode;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.mapper.MaterialMapper;
import com.library.muras.catalog.mapper.PublicMaterialMapper;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.StatusCount;
import com.library.muras.catalog.search.SearchMatchFinder;
import com.library.muras.catalog.search.SearchQuery;
import com.library.muras.catalog.service.MaterialQueryService;
import com.library.muras.catalog.service.OriginalLanguageService;
import com.library.muras.catalog.specification.MaterialSpecification;
import com.library.muras.common.Pages;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MaterialQueryServiceImpl implements MaterialQueryService {

    private static final String DEFAULT_TITLE_LANGUAGE = "ru";

    private final MaterialRepository materialRepository;
    private final MaterialMapper materialMapper;
    private final PublicMaterialMapper publicMaterialMapper;
    private final CurrentUserService currentUserService;
    private final SearchMatchFinder searchMatchFinder;

    @Transactional(readOnly = true)
    @Override
    public Page<MaterialResponse> getMyMaterials(MaterialFilterRequest filters, int page, int size) {
        User user = currentUserService.getCurrentUser();

        Specification<Material> spec = MaterialSpecification.isEnabled()
                .and(MaterialSpecification.createdBy(user.getId()))
                .and(MaterialSpecification.hasStatus(statusOf(filters)))
                .and(MaterialSpecification.withFilters(filters));

        return find(spec, filters, page, size, "createdAt", "updatedAt").map(materialMapper::toResponse);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<MaterialResponse> getAllMaterials(MaterialFilterRequest filters, int page, int size) {
        User user = currentUserService.getCurrentUser();
        if (user.getRole() != Role.SUPERADMIN) {
            throw new AccessDeniedException("Only superadmin can view all materials");
        }

        Specification<Material> spec = MaterialSpecification.isEnabled()
                .and(MaterialSpecification.hasStatus(statusOf(filters)))
                .and(MaterialSpecification.createdByOptional(filters == null ? null : filters.getCreatedById()))
                .and(MaterialSpecification.withFilters(filters));

        return find(spec, filters, page, size, "createdAt", "updatedAt").map(materialMapper::toResponse);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<PublicMaterialResponse> getPublicMaterials(MaterialFilterRequest filters, int page, int size) {
        // статус из запроса намеренно не используется: PUBLISHED остаётся публичным
        // до одобрения запроса удаления.
        Specification<Material> spec = MaterialSpecification.isPublished()
                .and(MaterialSpecification.withFilters(filters));

        // на сайте «новые» и «старые» считаются по дате публикации
        Page<PublicMaterialResponse> found = find(spec, filters, page, size, "publishedAt", "publishedAt")
                .map(publicMaterialMapper::toResponse);
        String search = filters == null ? null : filters.getSearch();
        if (SearchQuery.parse(search).isEmpty()) {
            return found;
        }
        List<UUID> ids = found.getContent().stream().map(PublicMaterialResponse::id).toList();
        Map<UUID, SearchMatch> matches = searchMatchFinder.find(ids, search, matchLanguage(filters.getLang()));
        return found.map(material ->
                PublicMaterialResponse.withSearchMatch(material, matches.get(material.id())));
    }

    @Transactional(readOnly = true)
    @Override
    public PublicMaterialResponse getPublicMaterialBySlug(String slug) {
        Material material = materialRepository
                .findBySlugAndMaterialStatusInAndEnabledTrue(
                        slug, List.of(MaterialStatus.PUBLISHED, MaterialStatus.DELETE_REQUESTED))
                .orElseThrow(() -> new NotFoundException(ErrorCode.MATERIAL_NOT_FOUND, "Material Not Found: " + slug));
        return publicMaterialMapper.toResponse(material);
    }

    private MaterialStatus statusOf(MaterialFilterRequest filters) {
        return filters == null ? null : filters.getStatus();
    }

    @Transactional(readOnly = true)
    @Override
    public MaterialStatsResponse getStats() {
        User user = currentUserService.getCurrentUser();
        List<StatusCount> rows = user.getRole() == Role.SUPERADMIN
                ? materialRepository.countByStatus()
                : materialRepository.countByStatusForUser(user.getId());

        Map<MaterialStatus, Long> byStatus = new EnumMap<>(MaterialStatus.class);
        for (MaterialStatus status : MaterialStatus.values()) {
            byStatus.put(status, 0L);
        }
        rows.forEach(row -> byStatus.put(row.getStatus(), row.getTotal()));
        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();
        return new MaterialStatsResponse(byStatus, total);
    }

    // dateProperty: по какой дате «новые/старые», defaultProperty: сортировка по умолчанию (сначала свежие)
    private Page<Material> find(Specification<Material> spec, MaterialFilterRequest filters, int page, int size,
                                String dateProperty, String defaultProperty) {
        MaterialSort sort = sortOf(filters);
        Sort order = switch (sort) {
            case UPDATED -> Sort.by(Sort.Direction.DESC, defaultProperty);
            case NEWEST -> Sort.by(Sort.Direction.DESC, dateProperty);
            case OLDEST -> Sort.by(Sort.Direction.ASC, dateProperty);
            case TITLE, RELEVANCE -> Sort.unsorted();
        };
        if (sort == MaterialSort.TITLE) {
            spec = spec.and(MaterialSpecification.orderByTitle(titleLanguage(filters.getLang())));
        } else if (sort == MaterialSort.RELEVANCE) {
            spec = spec.and(MaterialSpecification.orderByRelevance(filters.getSearch(), defaultProperty));
        }
        return materialRepository.findAll(spec, Pages.of(page, size, order));
    }

    private MaterialSort sortOf(MaterialFilterRequest filters) {
        if (filters == null) {
            return MaterialSort.UPDATED;
        }
        if (filters.getSort() != null) {
            return filters.getSort();
        }
        return SearchQuery.parse(filters.getSearch()).isEmpty() ? MaterialSort.UPDATED : MaterialSort.RELEVANCE;
    }

    private String matchLanguage(String lang) {
        return OriginalLanguageService.isMain(lang) ? lang : DEFAULT_TITLE_LANGUAGE;
    }

    private String titleLanguage(String lang) {
        if (lang == null || lang.isBlank()) {
            return DEFAULT_TITLE_LANGUAGE;
        }
        if (!OriginalLanguageService.isMain(lang)) {
            throw new BadRequestException(ErrorCode.INVALID_PARAMETER, "lang must be one of: ky, ru, en");
        }
        return lang;
    }
}
