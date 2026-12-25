package com.library.muras.notification.service;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.dal.enums.Role;
import com.library.muras.auth.dal.repository.UserRepository;
import com.library.muras.catalog.entity.Language;
import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.entity.MaterialTranslation;
import com.library.muras.catalog.entity.ReviewRemark;
import com.library.muras.catalog.enums.ReviewDecision;
import com.library.muras.catalog.enums.ReviewRequestType;
import com.library.muras.catalog.event.MaterialReviewEvent;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.ReviewRemarkRepository;
import com.library.muras.catalog.repository.TopicRequestRepository;
import com.library.muras.notification.config.MailProperties;
import com.library.muras.notification.service.impl.NotificationServiceImpl;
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

class NotificationServiceImplTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final MaterialRepository materialRepository = mock(MaterialRepository.class);
    private final ReviewRemarkRepository remarkRepository = mock(ReviewRemarkRepository.class);
    private final TopicRequestRepository topicRequestRepository = mock(TopicRequestRepository.class);
    private final EmailService emailService = mock(EmailService.class);
    private final NotificationServiceImpl service = new NotificationServiceImpl(userRepository, materialRepository,
            remarkRepository, topicRequestRepository, emailService, new MailProperties(true, "no-reply@muras.kg", "https://muras.kg/admin"));

    private final UUID requestId = UUID.randomUUID();
    private Material material;
    private User owner;

    @BeforeEach
    void setUp() {
        owner = user(Role.ADMIN, "Айбек", "aibek@muras.kg");
        material = new Material();
        material.setId(UUID.randomUUID());
        material.setCreatedBy(owner);
        material.getTranslations().add(translation("en", "Manas epic"));
        material.getTranslations().add(translation("ru", "Эпос Манас"));
        when(materialRepository.findById(material.getId())).thenReturn(Optional.of(material));
        when(userRepository.findAllByRoleAndEnabledTrue(Role.SUPERADMIN)).thenReturn(List.of(
                user(Role.SUPERADMIN, "Айгине", "aigine@muras.kg"),
                user(Role.SUPERADMIN, null, null)));
    }

    private User user(Role role, String name, String email) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setUsername("user" + user.getId().toString().substring(0, 4));
        user.setFullName(name);
        user.setEmail(email);
        user.setRole(role);
        return user;
    }

    private MaterialTranslation translation(String code, String title) {
        MaterialTranslation translation = new MaterialTranslation();
        translation.setLanguage(new Language(code, code));
        translation.setTitle(title);
        return translation;
    }

    private EmailMessage sentMessage() {
        ArgumentCaptor<EmailMessage> captor = ArgumentCaptor.forClass(EmailMessage.class);
        verify(emailService).send(captor.capture());
        return captor.getValue();
    }

    @Test
    void ownerLearnsThatMaterialWasReturned() {
        service.notifyMaterialReview(new MaterialReviewEvent(material.getId(), requestId, ReviewRequestType.PUBLISH,
                ReviewDecision.REJECTED, "Нет источника"));

        EmailMessage message = sentMessage();
        assertThat(message.to()).containsExactly("aibek@muras.kg");
        assertThat(message.subject()).isEqualTo("Материал возвращён на доработку");
        assertThat(message.text()).contains("«Эпос Манас»", "Комментарий: Нет источника",
                "https://muras.kg/admin/materials/" + material.getId());
    }

    @Test
    void returnEmailListsRemarksByVersion() {
        when(remarkRepository.findAllByReviewRequestIdOrderByCreatedAt(requestId)).thenReturn(List.of(
                remark("en", "Translate the description"),
                remark(null, "Нужен файл лучшего качества"),
                remark("ky", "Аталышын оңдоңуз")));

        service.notifyMaterialReview(new MaterialReviewEvent(material.getId(), requestId, ReviewRequestType.PUBLISH,
                ReviewDecision.REJECTED, null));

        String text = sentMessage().text();
        assertThat(text).doesNotContain("Комментарий");
        assertThat(text).containsSubsequence(
                "Замечания:",
                "Общие:", "- Нужен файл лучшего качества",
                "Кыргызская версия:", "- Аталышын оңдоңуз",
                "Английская версия:", "- Translate the description");
    }

    private ReviewRemark remark(String version, String text) {
        ReviewRemark remark = new ReviewRemark();
        remark.setVersionCode(version);
        remark.setText(text);
        return remark;
    }

    @Test
    void ownerLearnsThatMaterialWasPublished() {
        service.notifyMaterialReview(new MaterialReviewEvent(material.getId(), requestId, ReviewRequestType.PUBLISH,
                ReviewDecision.APPROVED, null));

        assertThat(sentMessage().subject()).isEqualTo("Материал опубликован");
    }

    @Test
    void ownerWithoutEmailIsSkipped() {
        owner.setEmail(null);

        service.notifyMaterialReview(new MaterialReviewEvent(material.getId(), requestId, ReviewRequestType.PUBLISH,
                ReviewDecision.APPROVED, null));

        verifyNoInteractions(emailService);
    }

    @Test
    void superadminsWithEmailGetNewSubmission() {
        service.notifyMaterialReview(new MaterialReviewEvent(material.getId(), requestId, ReviewRequestType.PUBLISH,
                ReviewDecision.PENDING, null));

        EmailMessage message = sentMessage();
        assertThat(message.to()).containsExactly("aigine@muras.kg");
        assertThat(message.replyTo()).isEqualTo("aibek@muras.kg");
        assertThat(message.text()).startsWith("Айбек отправил(а) на проверку материал «Эпос Манас»");
    }

    @Test
    void languageRequestGoesToSuperadmins() {
        service.notifyOriginalLanguageRequested(owner, "Казахский", "kk", "Для рукописей XIX века");

        EmailMessage message = sentMessage();
        assertThat(message.to()).containsExactly("aigine@muras.kg");
        assertThat(message.text()).contains("Язык: Казахский", "Код: kk", "Комментарий: Для рукописей XIX века");
    }

    @Test
    void languageRequestFailsWhenNoSuperadminHasEmail() {
        when(userRepository.findAllByRoleAndEnabledTrue(Role.SUPERADMIN)).thenReturn(List.of());

        assertThatThrownBy(() -> service.notifyOriginalLanguageRequested(owner, "Казахский", null, null))
                .isInstanceOf(BadRequestException.class);
        verify(emailService, never()).send(any());
    }
}
