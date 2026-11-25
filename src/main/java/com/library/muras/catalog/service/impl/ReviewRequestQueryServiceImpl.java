package com.library.muras.catalog.service.impl;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.service.impl.CurrentUserService;
import com.library.muras.catalog.dto.requests.ReviewRequestFilter;
import com.library.muras.catalog.dto.response.ReviewRequestListItem;
import com.library.muras.catalog.dto.response.ReviewRequestResponse;
import com.library.muras.catalog.entity.ReviewRequest;
import com.library.muras.catalog.mapper.ReviewRequestMapper;
import com.library.muras.catalog.repository.ReviewRequestRepository;
import com.library.muras.catalog.service.MaterialAccess;
import com.library.muras.catalog.service.ReviewRequestQueryService;
import com.library.muras.catalog.specification.ReviewRequestSpecification;
import com.library.muras.common.Pages;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReviewRequestQueryServiceImpl implements ReviewRequestQueryService {

    private final ReviewRequestRepository reviewRequestRepository;
    private final ReviewRequestMapper mapper;
    private final MaterialAccess materialAccess;
    private final CurrentUserService currentUserService;

    @Transactional(readOnly = true)
    @Override
    public Page<ReviewRequestListItem> getMyRequests(ReviewRequestFilter filter, int page, int size) {
        User user = currentUserService.getCurrentUser();
        Specification<ReviewRequest> spec = ReviewRequestSpecification.materialEnabled()
                .and(ReviewRequestSpecification.requestedBy(user.getId()))
                .and(ReviewRequestSpecification.withFilters(filter));
        return find(spec, filter, page, size);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<ReviewRequestListItem> getAllRequests(ReviewRequestFilter filter, int page, int size) {
        materialAccess.requireSuperAdmin(currentUserService.getCurrentUser());
        Specification<ReviewRequest> spec = ReviewRequestSpecification.materialEnabled()
                .and(ReviewRequestSpecification.requestedBy(filter == null ? null : filter.getRequestedById()))
                .and(ReviewRequestSpecification.withFilters(filter));
        return find(spec, filter, page, size);
    }

    @Transactional(readOnly = true)
    @Override
    public List<ReviewRequestResponse> getMaterialHistory(UUID materialId) {
        materialAccess.findVisible(materialId, currentUserService.getCurrentUser());
        return reviewRequestRepository.findAllByMaterialIdOrderByRequestedAtDesc(materialId).stream()
                .map(mapper::toResponse)
                .toList();
    }

    private Page<ReviewRequestListItem> find(Specification<ReviewRequest> spec, ReviewRequestFilter filter,
                                             int page, int size) {
        boolean oldestFirst = filter != null && filter.isOldestFirst();
        Sort sort = Sort.by(oldestFirst ? Sort.Direction.ASC : Sort.Direction.DESC, "requestedAt");
        return reviewRequestRepository.findAll(spec, Pages.of(page, size, sort)).map(mapper::toListItem);
    }
}
