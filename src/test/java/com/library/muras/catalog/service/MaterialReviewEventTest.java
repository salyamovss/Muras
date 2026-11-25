package com.library.muras.catalog.service;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.dal.enums.Role;
import com.library.muras.auth.service.impl.CurrentUserService;
import com.library.muras.catalog.dto.requests.ReviewReasonRequest;
import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.entity.ReviewRequest;
import com.library.muras.catalog.enums.MaterialStatus;
import com.library.muras.catalog.enums.ReviewDecision;
import com.library.muras.catalog.enums.ReviewRequestType;
import com.library.muras.catalog.event.MaterialReviewEvent;
import com.library.muras.catalog.mapper.MaterialMapper;
import com.library.muras.catalog.repository.MaterialRepository;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

// решения по материалу публикуют событие, по которому уходят письма
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MaterialReviewEventTest {

    @Mock MaterialRepository materialRepository;
    @Mock ReviewRequestRepository reviewRequestRepository;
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
        pending.setRequestType(ReviewRequestType.PUBLISH);
        when(reviewRequestRepository.findByMaterialIdAndDecision(material.getId(), ReviewDecision.PENDING))
                .thenReturn(Optional.of(pending));

        service.rejectPublication(material.getId(), new ReviewReasonRequest("Нет источника"));

        verify(eventPublisher).publishEvent(new MaterialReviewEvent(
                material.getId(), ReviewRequestType.PUBLISH, ReviewDecision.REJECTED, "Нет источника"));
    }

    @Test
    void deletionRequestPublishesEvent() {
        material.setMaterialStatus(MaterialStatus.PUBLISHED);
        when(currentUserService.getCurrentUser()).thenReturn(owner);
        when(reviewRequestRepository.findByMaterialIdAndDecision(material.getId(), ReviewDecision.PENDING))
                .thenReturn(Optional.empty());

        service.requestDeletion(material.getId(), new ReviewReasonRequest("Дубликат"));

        verify(eventPublisher).publishEvent(new MaterialReviewEvent(
                material.getId(), ReviewRequestType.DELETE, ReviewDecision.PENDING, "Дубликат"));
    }
}
