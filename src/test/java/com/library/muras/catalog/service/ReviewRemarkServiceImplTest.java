package com.library.muras.catalog.service;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.dal.enums.Role;
import com.library.muras.auth.service.impl.CurrentUserService;
import com.library.muras.catalog.dto.requests.ReviewRemarkRequest;
import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.entity.ReviewRemark;
import com.library.muras.catalog.entity.ReviewRequest;
import com.library.muras.catalog.enums.MaterialStatus;
import com.library.muras.catalog.enums.ReviewDecision;
import com.library.muras.catalog.enums.ReviewRequestType;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.ConflictException;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.mapper.ReviewRequestMapper;
import com.library.muras.catalog.mapper.ReviewRequestMapperImpl;
import com.library.muras.catalog.repository.ReviewRemarkRepository;
import com.library.muras.catalog.repository.ReviewRequestRepository;
import com.library.muras.catalog.service.impl.ReviewRemarkServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReviewRemarkServiceImplTest {

    @Mock ReviewRequestRepository reviewRequestRepository;
    @Mock ReviewRemarkRepository remarkRepository;
    @Spy ReviewRequestMapper mapper = new ReviewRequestMapperImpl();
    @Spy MaterialAccess materialAccess = new MaterialAccess(null);
    @Mock CurrentUserService currentUserService;
    @InjectMocks ReviewRemarkServiceImpl service;

    private Material material;
    private User superAdmin;
    private ReviewRequest pending;

    @BeforeEach
    void setUp() {
        superAdmin = user(Role.SUPERADMIN);
        material = new Material();
        material.setId(UUID.randomUUID());
        material.setMaterialStatus(MaterialStatus.PENDING_REVIEW);
        material.setOriginalLanguageCode("ky");
        pending = new ReviewRequest();
        pending.setId(UUID.randomUUID());
        pending.setRequestType(ReviewRequestType.PUBLISH);

        when(currentUserService.getCurrentUser()).thenReturn(superAdmin);
        doReturn(material).when(materialAccess).findVisible(eq(material.getId()), any());
        when(reviewRequestRepository.findByMaterialIdAndDecision(material.getId(), ReviewDecision.PENDING))
                .thenReturn(Optional.of(pending));
        when(remarkRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private User user(Role role) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setUsername("user");
        user.setRole(role);
        return user;
    }

    @Test
    void remarkIsAttachedToPendingRequest() {
        var response = service.addRemark(material.getId(), new ReviewRemarkRequest("ru", "  Опечатка в названии "));

        assertThat(response.versionCode()).isEqualTo("ru");
        assertThat(response.text()).isEqualTo("Опечатка в названии");
        assertThat(response.reviewRequestId()).isEqualTo(pending.getId());
    }

    @Test
    void remarkOnlyWhileUnderReview() {
        material.setMaterialStatus(MaterialStatus.REJECTED);

        assertThatThrownBy(() -> service.addRemark(material.getId(), new ReviewRemarkRequest(null, "text")))
                .isInstanceOf(ConflictException.class);
        verify(remarkRepository, never()).save(any());
    }

    @Test
    void noOriginalVersionWhenOriginalIsMainLanguage() {
        assertThatThrownBy(() -> service.addRemark(material.getId(), new ReviewRemarkRequest("original", "text")))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void originalVersionRemarkForOtherLanguage() {
        material.setOriginalLanguageCode("fa");

        assertThat(service.addRemark(material.getId(), new ReviewRemarkRequest("original", "text")).versionCode())
                .isEqualTo("original");
    }

    @Test
    void adminCannotAddRemarks() {
        when(currentUserService.getCurrentUser()).thenReturn(user(Role.ADMIN));

        assertThatThrownBy(() -> service.addRemark(material.getId(), new ReviewRemarkRequest(null, "text")))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void remarkOfOldReviewCannotBeDeleted() {
        ReviewRequest old = new ReviewRequest();
        old.setId(UUID.randomUUID());
        ReviewRemark remark = new ReviewRemark();
        remark.setId(UUID.randomUUID());
        remark.setReviewRequest(old);
        when(remarkRepository.findById(remark.getId())).thenReturn(Optional.of(remark));

        assertThatThrownBy(() -> service.deleteRemark(material.getId(), remark.getId()))
                .isInstanceOf(NotFoundException.class);
        verify(remarkRepository, never()).delete(any());
    }

    @Test
    void currentRemarksAreHiddenAfterPublication() {
        ReviewRequest approved = new ReviewRequest();
        approved.setId(UUID.randomUUID());
        approved.setDecision(ReviewDecision.APPROVED);
        when(reviewRequestRepository.findFirstByMaterialIdAndRequestTypeOrderByRequestedAtDesc(
                material.getId(), ReviewRequestType.PUBLISH)).thenReturn(Optional.of(approved));

        assertThat(service.getCurrentRemarks(material.getId())).isEmpty();
        verify(remarkRepository, never()).findAllByReviewRequestIdOrderByCreatedAt(any());
    }

    @Test
    void ownerSeesRemarksOfReturnedMaterial() {
        when(currentUserService.getCurrentUser()).thenReturn(user(Role.ADMIN));
        pending.setDecision(ReviewDecision.REJECTED);
        ReviewRemark remark = new ReviewRemark();
        remark.setVersionCode("en");
        remark.setText("Fix the title");
        when(reviewRequestRepository.findFirstByMaterialIdAndRequestTypeOrderByRequestedAtDesc(
                material.getId(), ReviewRequestType.PUBLISH)).thenReturn(Optional.of(pending));
        when(remarkRepository.findAllByReviewRequestIdOrderByCreatedAt(pending.getId())).thenReturn(List.of(remark));

        assertThat(service.getCurrentRemarks(material.getId()))
                .extracting("versionCode", "text")
                .containsExactly(tuple("en", "Fix the title"));
    }
}
