package com.library.muras.catalog.service.impl;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.service.impl.CurrentUserService;
import com.library.muras.catalog.dto.requests.CategorySaveRequest;
import com.library.muras.catalog.dto.requests.TopicRequestCreateRequest;
import com.library.muras.catalog.dto.response.CategoryResponse;
import com.library.muras.catalog.dto.response.TopicRequestResponse;
import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.entity.TopicRequest;
import com.library.muras.catalog.enums.TopicRequestStatus;
import com.library.muras.catalog.event.TopicRequestEvent;
import com.library.muras.catalog.exception.ConflictException;
import com.library.muras.catalog.exception.ErrorCode;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.TopicRequestRepository;
import com.library.muras.catalog.service.CategoryService;
import com.library.muras.catalog.service.TopicRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TopicRequestServiceImpl implements TopicRequestService {

    private final TopicRequestRepository topicRequestRepository;
    private final MaterialRepository materialRepository;
    private final CategoryService categoryService;
    private final CurrentUserService currentUserService;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public TopicRequestResponse create(TopicRequestCreateRequest request) {
        User admin = currentUserService.getCurrentUser();
        String name = request.name().trim();
        if (topicRequestRepository.existsByRequestedBy_IdAndStatusAndNameIgnoreCase(
                admin.getId(), TopicRequestStatus.NEW, name)) {
            throw new ConflictException(ErrorCode.TOPIC_ALREADY_REQUESTED, "Topic is already requested: " + name);
        }
        TopicRequest topicRequest = new TopicRequest();
        topicRequest.setName(name);
        topicRequest.setLanguage(request.language());
        topicRequest.setComment(request.comment() == null || request.comment().isBlank()
                ? null : request.comment().trim());
        topicRequest.setRequestedBy(admin);
        if (request.materialId() != null) {
            topicRequest.setMaterial(findOwnMaterial(request.materialId(), admin));
        }
        topicRequestRepository.save(topicRequest);
        eventPublisher.publishEvent(new TopicRequestEvent(topicRequest.getId()));
        return toResponse(topicRequest);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TopicRequestResponse> getNew() {
        return topicRequestRepository.findAllByStatusOrderByCreatedAtAsc(TopicRequestStatus.NEW).stream()
                .map(TopicRequestServiceImpl::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public CategoryResponse approve(UUID id, CategorySaveRequest request) {
        TopicRequest topicRequest = findNew(id);
        // скрытую тему админ не увидит в форме, поэтому по запросу она всегда видимая
        CategoryResponse category = categoryService.create(new CategorySaveRequest(
                request.slug(), request.names(), request.descriptions(), true));
        resolve(topicRequest, TopicRequestStatus.ADDED);
        return category;
    }

    @Override
    @Transactional
    public void decline(UUID id, String reason) {
        TopicRequest topicRequest = findNew(id);
        topicRequest.setDeclineReason(reason.trim());
        resolve(topicRequest, TopicRequestStatus.DECLINED);
    }

    private void resolve(TopicRequest topicRequest, TopicRequestStatus status) {
        topicRequest.setStatus(status);
        topicRequest.setResolvedBy(currentUserService.getCurrentUser());
        topicRequest.setResolvedAt(Instant.now());
        eventPublisher.publishEvent(new TopicRequestEvent(topicRequest.getId()));
    }

    // запись блокируется, чтобы два суперадмина не ответили на один запрос
    private TopicRequest findNew(UUID id) {
        TopicRequest topicRequest = topicRequestRepository.findForUpdate(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.TOPIC_REQUEST_NOT_FOUND, "Topic request not found: " + id));
        if (topicRequest.getStatus() != TopicRequestStatus.NEW) {
            throw new ConflictException(ErrorCode.TOPIC_REQUEST_RESOLVED, "Topic request is already resolved: " + id);
        }
        return topicRequest;
    }

    private Material findOwnMaterial(UUID id, User admin) {
        return materialRepository.findById(id)
                .filter(m -> m.getCreatedBy() != null && m.getCreatedBy().getId().equals(admin.getId()))
                .orElseThrow(() -> new NotFoundException(ErrorCode.MATERIAL_NOT_FOUND, "Material not found: " + id));
    }

    private static TopicRequestResponse toResponse(TopicRequest r) {
        Material material = r.getMaterial();
        return new TopicRequestResponse(r.getId(), r.getName(), r.getLanguage(), r.getComment(), r.getStatus(),
                r.getRequestedBy().displayName(),
                material == null ? null : material.getId(),
                material == null ? null : material.displayTitle(),
                r.getCreatedAt());
    }
}
