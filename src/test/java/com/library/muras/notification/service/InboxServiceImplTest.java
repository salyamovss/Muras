package com.library.muras.notification.service;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.dal.enums.Role;
import com.library.muras.auth.dal.repository.UserRepository;
import com.library.muras.auth.service.impl.CurrentUserService;
import com.library.muras.catalog.entity.Language;
import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.entity.MaterialTranslation;
import com.library.muras.catalog.entity.TopicRequest;
import com.library.muras.catalog.enums.ReviewDecision;
import com.library.muras.catalog.enums.ReviewRequestType;
import com.library.muras.catalog.enums.TopicRequestStatus;
import com.library.muras.catalog.event.MaterialReviewEvent;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.TopicRequestRepository;
import com.library.muras.notification.entity.Notification;
import com.library.muras.notification.entity.NotificationType;
import com.library.muras.notification.repository.NotificationRepository;
import com.library.muras.notification.service.impl.InboxServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class InboxServiceImplTest {

    private final NotificationRepository notificationRepository = mock(NotificationRepository.class);
    private final MaterialRepository materialRepository = mock(MaterialRepository.class);
    private final TopicRequestRepository topicRequestRepository = mock(TopicRequestRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final CurrentUserService currentUserService = mock(CurrentUserService.class);
    private final InboxServiceImpl service = new InboxServiceImpl(notificationRepository, materialRepository,
            topicRequestRepository, userRepository, currentUserService);

    private Material material;
    private User owner;
    private User superAdmin;

    @BeforeEach
    void setUp() {
        owner = user(Role.ADMIN, "Айбек");
        superAdmin = user(Role.SUPERADMIN, "Айгине");
        material = new Material();
        material.setId(UUID.randomUUID());
        material.setCreatedBy(owner);
        material.getTranslations().add(translation("en", "Manas epic"));
        material.getTranslations().add(translation("ru", "Эпос Манас"));
        when(materialRepository.findById(material.getId())).thenReturn(Optional.of(material));
        when(userRepository.findAllByRoleAndEnabledTrue(Role.SUPERADMIN)).thenReturn(List.of(superAdmin));
    }

    @Test
    void submissionNotifiesSuperadminsAndAuthor() {
        service.recordMaterialReview(event(ReviewRequestType.PUBLISH, ReviewDecision.PENDING, null));

        List<Notification> saved = saved(2);
        assertThat(saved).extracting(Notification::getUserId).containsExactly(superAdmin.getId(), owner.getId());
        assertThat(saved).extracting(Notification::getType)
                .containsExactly(NotificationType.REVIEW_REQUESTED, NotificationType.SUBMITTED);
        assertThat(saved.get(0).getMaterialTitle()).isEqualTo("Эпос Манас");
        assertThat(saved.get(0).getActorName()).isEqualTo("Айбек");
    }

    @Test
    void returnGoesToAuthorWithComment() {
        service.recordMaterialReview(event(ReviewRequestType.PUBLISH, ReviewDecision.REJECTED, " Уточните права "));

        Notification saved = saved(1).get(0);
        assertThat(saved.getUserId()).isEqualTo(owner.getId());
        assertThat(saved.getType()).isEqualTo(NotificationType.RETURNED);
        assertThat(saved.getComment()).isEqualTo("Уточните права");
    }

    @Test
    void deletionDecisionsGoToAuthor() {
        service.recordMaterialReview(event(ReviewRequestType.DELETE, ReviewDecision.APPROVED, null));

        assertThat(saved(1).get(0).getType()).isEqualTo(NotificationType.DELETION_APPROVED);
    }

    @Test
    void unpublishedBySuperadminHasOwnType() {
        service.recordMaterialReview(new MaterialReviewEvent(material.getId(), UUID.randomUUID(),
                ReviewRequestType.DELETE, ReviewDecision.APPROVED, "Нарушены права", true));

        Notification saved = saved(1).get(0);
        assertThat(saved.getType()).isEqualTo(NotificationType.UNPUBLISHED);
        assertThat(saved.getComment()).isEqualTo("Нарушены права");
    }

    @Test
    void topicRequestGoesToSuperadmins() {
        TopicRequest request = topicRequest(TopicRequestStatus.NEW);
        request.setComment("Нет темы для охоты");

        service.recordTopicRequest(request.getId());

        Notification saved = saved(1).get(0);
        assertThat(saved.getUserId()).isEqualTo(superAdmin.getId());
        assertThat(saved.getType()).isEqualTo(NotificationType.TOPIC_REQUESTED);
        assertThat(saved.getTopicName()).isEqualTo("Охота");
        assertThat(saved.getMaterialTitle()).isEqualTo("Эпос Манас");
        assertThat(saved.getActorName()).isEqualTo("Айбек");
        assertThat(saved.getComment()).isEqualTo("Нет темы для охоты");
    }

    @Test
    void topicAnswerGoesToAdmin() {
        TopicRequest request = topicRequest(TopicRequestStatus.DECLINED);
        request.setDeclineReason("Есть тема «Промыслы»");

        service.recordTopicRequest(request.getId());

        Notification saved = saved(1).get(0);
        assertThat(saved.getUserId()).isEqualTo(owner.getId());
        assertThat(saved.getType()).isEqualTo(NotificationType.TOPIC_DECLINED);
        assertThat(saved.getComment()).isEqualTo("Есть тема «Промыслы»");
    }

    @Test
    void cannotReadOthersNotification() {
        when(currentUserService.getCurrentUser()).thenReturn(owner);
        UUID id = UUID.randomUUID();
        when(notificationRepository.findByIdAndUserId(id, owner.getId())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.markRead(id)).isInstanceOf(NotFoundException.class);
    }

    private TopicRequest topicRequest(TopicRequestStatus status) {
        TopicRequest request = new TopicRequest();
        request.setId(UUID.randomUUID());
        request.setName("Охота");
        request.setStatus(status);
        request.setMaterial(material);
        request.setRequestedBy(owner);
        when(topicRequestRepository.findById(request.getId())).thenReturn(Optional.of(request));
        return request;
    }

    private List<Notification> saved(int count) {
        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository, times(count)).save(captor.capture());
        return captor.getAllValues();
    }

    private MaterialReviewEvent event(ReviewRequestType type, ReviewDecision decision, String comment) {
        return new MaterialReviewEvent(material.getId(), UUID.randomUUID(), type, decision, comment);
    }

    private static User user(Role role, String name) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setUsername(name.toLowerCase());
        user.setFullName(name);
        user.setRole(role);
        return user;
    }

    private static MaterialTranslation translation(String code, String title) {
        MaterialTranslation translation = new MaterialTranslation();
        translation.setLanguage(new Language(code, code));
        translation.setTitle(title);
        return translation;
    }
}
