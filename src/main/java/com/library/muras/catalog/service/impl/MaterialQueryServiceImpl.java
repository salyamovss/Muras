package com.library.muras.catalog.service.impl;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.dal.enums.Role;
import com.library.muras.auth.service.impl.CurrentUserService;
import com.library.muras.catalog.dto.requests.MaterialFilterRequest;
import com.library.muras.catalog.dto.response.MaterialResponse;
import com.library.muras.catalog.dto.response.PublicMaterialResponse;
import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.enums.MaterialStatus;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.mapper.MaterialMapper;
import com.library.muras.catalog.mapper.PublicMaterialMapper;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.service.MaterialQueryService;
import com.library.muras.catalog.specification.MaterialSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MaterialQueryServiceImpl implements MaterialQueryService {

    private static final int MAX_PAGE_SIZE = 100;

    private final MaterialRepository materialRepository;
    private final MaterialMapper materialMapper;
    private final PublicMaterialMapper publicMaterialMapper;
    private final CurrentUserService currentUserService;

    @Transactional(readOnly = true)
    @Override
    public Page<MaterialResponse> getMyMaterials(MaterialFilterRequest filters, int page, int size) {
        User user = currentUserService.getCurrentUser();

        Specification<Material> spec = MaterialSpecification.isEnabled()
                .and(MaterialSpecification.createdBy(user.getId()))
                .and(MaterialSpecification.hasStatus(statusOf(filters)))
                .and(MaterialSpecification.withFilters(filters));

        return materialRepository.findAll(spec, pageable(page, size, "updatedAt"))
                .map(materialMapper::toResponse);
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
                .and(MaterialSpecification.withFilters(filters));

        return materialRepository.findAll(spec, pageable(page, size, "updatedAt"))
                .map(materialMapper::toResponse);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<PublicMaterialResponse> getPublicMaterials(MaterialFilterRequest filters, int page, int size) {
        // статус из запроса намеренно не используется: PUBLISHED остаётся публичным
        // до одобрения запроса удаления.
        Specification<Material> spec = MaterialSpecification.isPublished()
                .and(MaterialSpecification.withFilters(filters));

        return materialRepository.findAll(spec, pageable(page, size, "publishedAt"))
                .map(publicMaterialMapper::toResponse);
    }

    @Transactional(readOnly = true)
    @Override
    public PublicMaterialResponse getPublicMaterialBySlug(String slug) {
        Material material = materialRepository
                .findBySlugAndMaterialStatusInAndEnabledTrue(
                        slug, List.of(MaterialStatus.PUBLISHED, MaterialStatus.DELETE_REQUESTED))
                .orElseThrow(() -> new NotFoundException("Material Not Found: " + slug));
        return publicMaterialMapper.toResponse(material);
    }

    private MaterialStatus statusOf(MaterialFilterRequest filters) {
        return filters == null ? null : filters.getStatus();
    }

    private Pageable pageable(int page, int size, String sortProperty) {
        if (page < 0) {
            throw new BadRequestException("Page cannot be negative");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new BadRequestException("Size must be between 1 and " + MAX_PAGE_SIZE);
        }
        return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, sortProperty));
    }
}
