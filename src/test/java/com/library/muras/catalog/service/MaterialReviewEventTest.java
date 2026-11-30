package com.library.muras.catalog.service;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.dal.enums.Role;
import com.library.muras.auth.service.impl.CurrentUserService;
import com.library.muras.catalog.dto.requests.RejectPublicationRequest;
import com.library.muras.catalog.dto.requests.ReviewReasonRequest;
import com.library.muras.catalog.dto.requests.UnpublishRequest;
import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.entity.ReviewRequest;
import com.library.muras.catalog.enums.MaterialStatus;
import com.library.muras.catalog.enums.ReviewDecision;
import com.library.muras.catalog.enums.ReviewRequestType;
import com.library.muras.catalog.event.MaterialReviewEvent;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.ConflictException;
import com.library.muras.catalog.mapper.MaterialMapper;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.ReviewRemarkRepository;
import com.library.muras.catalog.repository.ReviewRequestRepository;
import com.library.muras.catalog.service.impl.MaterialServiceImpl;
import org.mockito.Spy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

// решения по материалу публикуют событие, по которому уходят письма
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MaterialReviewEventTest {

    @Mock MaterialRepository materialRepository;
    @Mock ReviewRequestRepository reviewRequestRepository;
    @Mock ReviewRemarkRepository reviewRemarkRepository;
    @Mock MaterialMapper materialMapper;
    @Mock CurrentUserService currentUserService;
    @Spy MaterialAccess materialAccess = new MaterialAccess(null);
    @Mock ApplicationEventPublisher eventPublisher;
    @InjectMocks MaterialServiceImpl service;

    private Material material;
    private User owner;

    @BeforeEach
    void setUp() {
        owner = new User();
        owner.setId(UUID.randomUUID());
        owner.setRole(Role.ADMIN);
        material = new Material();
        material.setId(UUID.randomUUID());
        material.setCreatedBy(owner);
        material.setMaterialStatus(MaterialStatus.PENDING_REVIEW);
        doReturn(material).when(materialAccess).findVisible(eq(material.getId()), any());
        when(materialRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void returnForRevisionPublishesEvent() {
        User superAdmin = new User();
        superAdmin.setId(UUID.randomUUID());
        superAdmin.setRole(Role.SUPERADMIN);
        when(currentUserService.getCurrentUser()).thenReturn(superAdmin);
        ReviewRequest pending = new ReviewRequest();
        pending.setId(UUID.randomUUID());
        pending.setRequestType(ReviewRequestType.PUBLISH);
        when(reviewRequestRepository.findByMaterialIdAndDecision(material.getId(), ReviewDecision.PENDING))
                .thenReturn(Optional.of(pending));

        service.rejectPublication(material.getId(), new RejectPublicationRequest("Нет источника"));

        verify(eventPublisher).publishEvent(new MaterialReviewEvent(
                material.getId(), pending.getId(), ReviewRequestType.PUBLISH, ReviewDecision.REJECTED, "Нет источника"));
    }

    @Test
    void returnWithoutReasonNeedsRemarks() {
        ReviewRequest pending = pendingPublishRequestBySuperadmin();
        when(reviewRemarkRepository.countByReviewRequestId(pending.getId())).thenReturn(0L);

        assertThatThrownBy(() -> service.rejectPublication(material.getId(), new RejectPublicationRequest("  ")))
                .isInstanceOf(BadRequestException.class);
        assertThat(material.getMaterialStatus()).isEqualTo(MaterialStatus.PENDING_REVIEW);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void returnWithRemarksOnly() {
        ReviewRequest pending = pendingPublishRequestBySuperadmin();
        when(reviewRemarkRepository.countByReviewRequestId(pending.getId())).thenReturn(2L);

        service.rejectPublication(material.getId(), null);

        assertThat(material.getMaterialStatus()).isEqualTo(MaterialStatus.REJECTED);
        assertThat(pending.getDecision()).isEqualTo(ReviewDecision.REJECTED);
        assertThat(pending.getDecisionComment()).isNull();
    }

    private ReviewRequest pendingPublishRequestBySuperadmin() {
        User superAdmin = new User();
        superAdmin.setId(UUID.randomUUID());
        superAdmin.setRole(Role.SUPERADMIN);
        when(currentUserService.getCurrentUser()).thenReturn(superAdmin);
        ReviewRequest pending = new ReviewRequest();
        pending.setId(UUID.randomUUID());
        pending.setRequestType(ReviewRequestType.PUBLISH);
        when(reviewRequestRepository.findByMaterialIdAndDecision(material.getId(), ReviewDecision.PENDING))
                .thenReturn(Optional.of(pending));
        return pending;
    }

    @Test
    void deletionRequestPublishesEvent() {
        material.setMaterialStatus(MaterialStatus.PUBLISHED);
        when(currentUserService.getCurrentUser()).thenReturn(owner);
        when(reviewRequestRepository.findByMaterialIdAndDecision(material.getId(), ReviewDecision.PENDING))
                .thenReturn(Optional.empty());
        UUID requestId = UUID.randomUUID();
        when(reviewRequestRepository.save(any())).thenAnswer(inv -> {
            ReviewRequest request = inv.getArgument(0);
            request.setId(requestId);
            return request;
        });

        service.requestDeletion(material.getId(), new ReviewReasonRequest("Дубликат"));

        verify(eventPublisher).publishEvent(new MaterialReviewEvent(
                material.getId(), requestId, ReviewRequestType.DELETE, ReviewDecision.PENDING, "Дубликат"));
    }

    @Test
    void superadminUnpublishesWithoutRequest() {
        material.setMaterialStatus(MaterialStatus.PUBLISHED);
        User superAdmin = superAdmin();
        UUID requestId = UUID.randomUUID();
        when(reviewRequestRepository.save(any())).thenAnswer(inv -> {
            ReviewRequest request = inv.getArgument(0);
            request.setId(requestId);
            return request;
        });

        service.unpublish(material.getId(), new UnpublishRequest(" Нарушены права "));

        assertThat(material.getMaterialStatus()).isEqualTo(MaterialStatus.ARCHIVED);
        assertThat(material.getPublishedAt()).isNull();
        verify(reviewRequestRepository).save(argThat(request -> request.getDecision() == ReviewDecision.APPROVED
                && request.getRequestType() == ReviewRequestType.DELETE
                && request.getRequestedBy() == superAdmin
                && "Нарушены права".equals(request.getRequestReason())));
        verify(eventPublisher).publishEvent(new MaterialReviewEvent(material.getId(), requestId,
                ReviewRequestType.DELETE, ReviewDecision.APPROVED, "Нарушены права", true));
    }

    @Test
    void unpublishClosesPendingDeletionRequest() {
        material.setMaterialStatus(MaterialStatus.DELETE_REQUESTED);
        superAdmin();
        ReviewRequest pending = new ReviewRequest();
        pending.setId(UUID.randomUUID());
        pending.setRequestType(ReviewRequestType.DELETE);
        when(reviewRequestRepository.findByMaterialIdAndDecision(material.getId(), ReviewDecision.PENDING))
                .thenReturn(Optional.of(pending));

        service.unpublish(material.getId(), null);

        assertThat(pending.getDecision()).isEqualTo(ReviewDecision.APPROVED);
        assertThat(material.getMaterialStatus()).isEqualTo(MaterialStatus.ARCHIVED);
    }

    @Test
    void unpublishNeedsPublishedMaterial() {
        material.setMaterialStatus(MaterialStatus.DRAFT);
        superAdmin();

        assertThatThrownBy(() -> service.unpublish(material.getId(), null))
                .isInstanceOf(ConflictException.class);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void archivedMaterialGoesBackToAuthor() {
        material.setMaterialStatus(MaterialStatus.ARCHIVED);
        superAdmin();

        service.returnToAuthor(material.getId());

        assertThat(material.getMaterialStatus()).isEqualTo(MaterialStatus.DRAFT);
    }

    private User superAdmin() {
        User superAdmin = new User();
        superAdmin.setId(UUID.randomUUID());
        superAdmin.setRole(Role.SUPERADMIN);
        when(currentUserService.getCurrentUser()).thenReturn(superAdmin);
        return superAdmin;
    }
}
