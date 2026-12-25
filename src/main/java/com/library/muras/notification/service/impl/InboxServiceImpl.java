package com.library.muras.notification.service.impl;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.dal.enums.Role;
import com.library.muras.auth.dal.repository.UserRepository;
import com.library.muras.auth.service.impl.CurrentUserService;
import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.entity.TopicRequest;
import com.library.muras.catalog.enums.ReviewDecision;
import com.library.muras.catalog.enums.ReviewRequestType;
import com.library.muras.catalog.enums.TopicRequestStatus;
import com.library.muras.catalog.event.MaterialReviewEvent;
import com.library.muras.catalog.exception.ErrorCode;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.TopicRequestRepository;
import com.library.muras.common.Pages;
import com.library.muras.notification.dto.response.NotificationResponse;
import com.library.muras.notification.entity.Notification;
import com.library.muras.notification.entity.NotificationType;
import com.library.muras.notification.repository.NotificationRepository;
import com.library.muras.notification.service.InboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InboxServiceImpl implements InboxService {

    private static final int TITLE_MAX = 300;

    private final NotificationRepository notificationRepository;
    private final MaterialRepository materialRepository;
    private final TopicRequestRepository topicRequestRepository;
    private final UserRepository userRepository;
    private final CurrentUserService currentUserService;

    @Override
    @Transactional
    public void recordMaterialReview(MaterialReviewEvent event) {
        Material material = materialRepository.findById(event.materialId()).orElse(null);
        if (material == null) {
            return;
        }
        User owner = material.getCreatedBy();
        String title = titleOf(material);
        boolean publish = event.type() == ReviewRequestType.PUBLISH;

        if (event.decision() == ReviewDecision.PENDING) {
            NotificationType forSuperadmins = publish
                    ? NotificationType.REVIEW_REQUESTED
                    : NotificationType.DELETION_REQUESTED;
            String actor = owner == null ? null : owner.displayName();
            userRepository.findAllByRoleAndEnabledTrue(Role.SUPERADMIN).stream()
                    .filter(u -> owner == null || !u.getId().equals(owner.getId()))
                    .forEach(u -> save(u.getId(), forSuperadmins, material, title, actor, event.comment()));
            if (owner != null && publish) {
                save(owner.getId(), NotificationType.SUBMITTED, material, title, null, null);
            }
            return;
        }

        if (owner == null) {
            return;
        }
        boolean approved = event.decision() == ReviewDecision.APPROVED;
        NotificationType type;
        if (publish) {
            type = approved ? NotificationType.PUBLISHED : NotificationType.RETURNED;
        } else {
            type = !approved ? NotificationType.DELETION_REJECTED
                    : event.byReviewer() ? NotificationType.UNPUBLISHED : NotificationType.DELETION_APPROVED;
        }
        save(owner.getId(), type, material, title, null, event.comment());
    }

    @Override
    @Transactional
    public void recordTopicRequest(UUID requestId) {
        TopicRequest request = topicRequestRepository.findById(requestId).orElse(null);
        if (request == null) {
            return;
        }
        User admin = request.getRequestedBy();
        if (request.getStatus() == TopicRequestStatus.NEW) {
            userRepository.findAllByRoleAndEnabledTrue(Role.SUPERADMIN).forEach(u ->
                    saveTopic(u.getId(), NotificationType.TOPIC_REQUESTED, request, admin.displayName(), request.getComment()));
        } else if (request.getStatus() == TopicRequestStatus.ADDED) {
            saveTopic(admin.getId(), NotificationType.TOPIC_ADDED, request, null, null);
        } else {
            saveTopic(admin.getId(), NotificationType.TOPIC_DECLINED, request, null, request.getDeclineReason());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationResponse> getMine(int page, int size) {
        UUID userId = currentUserService.getCurrentUser().getId();
        return notificationRepository
                .findAllByUserIdOrderByCreatedAtDesc(userId, Pages.of(page, size, Sort.unsorted()))
                .map(InboxServiceImpl::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public long countUnread() {
        return notificationRepository.countByUserIdAndReadAtIsNull(currentUserService.getCurrentUser().getId());
    }

    @Override
    @Transactional
    public void markRead(UUID id) {
        UUID userId = currentUserService.getCurrentUser().getId();
        Notification notification = notificationRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.NOTIFICATION_NOT_FOUND, "Notification Not Found: " + id));
        if (notification.getReadAt() == null) {
            notification.setReadAt(Instant.now());
        }
    }

    @Override
    @Transactional
    public void markAllRead() {
        notificationRepository.markAllRead(currentUserService.getCurrentUser().getId(), Instant.now());
    }

    private void save(UUID userId, NotificationType type, Material material, String title, String actor,
                      String comment) {
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setType(type);
        notification.setMaterialId(material.getId());
        notification.setMaterialTitle(title);
        notification.setActorName(actor);
        notification.setComment(comment == null || comment.isBlank() ? null : comment.strip());
        notificationRepository.save(notification);
    }

    private void saveTopic(UUID userId, NotificationType type, TopicRequest request, String actor, String comment) {
        Material material = request.getMaterial();
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setType(type);
        notification.setTopicName(request.getName());
        if (material != null) {
            notification.setMaterialId(material.getId());
            notification.setMaterialTitle(titleOf(material));
        }
        notification.setActorName(actor);
        notification.setComment(comment);
        notificationRepository.save(notification);
    }

    private static String titleOf(Material material) {
        String title = material.displayTitle();
        return title != null && title.length() > TITLE_MAX ? title.substring(0, TITLE_MAX) : title;
    }

    private static NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(n.getId(), n.getType(), n.getMaterialId(), n.getMaterialTitle(),
                n.getTopicName(), n.getActorName(), n.getComment(), n.getCreatedAt(), n.getReadAt() != null);
    }
}
