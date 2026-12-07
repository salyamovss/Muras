package com.library.muras.catalog.service.impl;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.service.impl.CurrentUserService;
import com.library.muras.catalog.dto.requests.ReviewRemarkRequest;
import com.library.muras.catalog.dto.response.ReviewRemarkResponse;
import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.entity.ReviewRemark;
import com.library.muras.catalog.entity.ReviewRequest;
import com.library.muras.catalog.enums.MaterialStatus;
import com.library.muras.catalog.enums.ReviewDecision;
import com.library.muras.catalog.enums.ReviewRequestType;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.ConflictException;
import com.library.muras.catalog.exception.ErrorCode;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.mapper.ReviewRequestMapper;
import com.library.muras.catalog.repository.ReviewRemarkRepository;
import com.library.muras.catalog.repository.ReviewRequestRepository;
import com.library.muras.catalog.service.MaterialAccess;
import com.library.muras.catalog.service.OriginalLanguageService;
import com.library.muras.catalog.service.ReviewRemarkService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReviewRemarkServiceImpl implements ReviewRemarkService {

    private static final String ORIGINAL = "original";

    private final ReviewRequestRepository reviewRequestRepository;
    private final ReviewRemarkRepository remarkRepository;
    private final ReviewRequestMapper mapper;
    private final MaterialAccess materialAccess;
    private final CurrentUserService currentUserService;

    @Transactional(readOnly = true)
    @Override
    public List<ReviewRemarkResponse> getCurrentRemarks(UUID materialId) {
        User user = currentUserService.getCurrentUser();
        materialAccess.findVisible(materialId, user);
        return reviewRequestRepository
                .findFirstByMaterialIdAndRequestTypeOrderByRequestedAtDesc(materialId, ReviewRequestType.PUBLISH)
                .filter(request -> request.getDecision() != ReviewDecision.APPROVED)
                .map(request -> remarkRepository.findAllByReviewRequestIdOrderByCreatedAt(request.getId()))
                .orElse(List.of())
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional
    @Override
    public ReviewRemarkResponse addRemark(UUID materialId, ReviewRemarkRequest request) {
        User user = currentUserService.getCurrentUser();
        materialAccess.requireSuperAdmin(user);
        Material material = materialAccess.findVisible(materialId, user);
        ReviewRequest pending = findPendingPublishRequest(material);

        if (ORIGINAL.equals(request.versionCode())
                && OriginalLanguageService.isMain(material.getOriginalLanguageCode())) {
            throw new BadRequestException(ErrorCode.NO_ORIGINAL_VERSION, "Material has no separate original version");
        }

        ReviewRemark remark = new ReviewRemark();
        remark.setReviewRequest(pending);
        remark.setVersionCode(request.versionCode());
        remark.setText(request.text().trim());
        remark.setCreatedBy(user);
        return mapper.toResponse(remarkRepository.save(remark));
    }

    @Transactional
    @Override
    public void deleteRemark(UUID materialId, UUID remarkId) {
        User user = currentUserService.getCurrentUser();
        materialAccess.requireSuperAdmin(user);
        Material material = materialAccess.findVisible(materialId, user);
        ReviewRequest pending = findPendingPublishRequest(material);

        ReviewRemark remark = remarkRepository.findById(remarkId)
                .filter(r -> r.getReviewRequest().getId().equals(pending.getId()))
                .orElseThrow(() -> new NotFoundException(ErrorCode.REMARK_NOT_FOUND, "Remark Not Found: " + remarkId));
        remarkRepository.delete(remark);
    }

    // замечания пишутся только пока материал на проверке; после решения они остаются в истории
    private ReviewRequest findPendingPublishRequest(Material material) {
        if (material.getMaterialStatus() != MaterialStatus.PENDING_REVIEW) {
            throw new ConflictException(ErrorCode.REVIEW_NOT_ACTIVE, "Remarks can be changed only while the material is under review");
        }
        return reviewRequestRepository.findByMaterialIdAndDecision(material.getId(), ReviewDecision.PENDING)
                .orElseThrow(() -> new ConflictException(ErrorCode.REVIEW_NOT_ACTIVE, "No pending review request for this material"));
    }
}
