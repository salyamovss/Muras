package com.library.muras.catalog.service;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.service.impl.CurrentUserService;
import com.library.muras.catalog.dto.requests.CategorySaveRequest;
import com.library.muras.catalog.dto.requests.TopicRequestCreateRequest;
import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.entity.TopicRequest;
import com.library.muras.catalog.enums.TopicRequestStatus;
import com.library.muras.catalog.event.TopicRequestEvent;
import com.library.muras.catalog.exception.ConflictException;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.TopicRequestRepository;
import com.library.muras.catalog.service.impl.TopicRequestServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TopicRequestServiceImplTest {

    private final TopicRequestRepository repository = mock(TopicRequestRepository.class);
    private final MaterialRepository materialRepository = mock(MaterialRepository.class);
    private final CategoryService categoryService = mock(CategoryService.class);
    private final CurrentUserService currentUserService = mock(CurrentUserService.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final TopicRequestServiceImpl service = new TopicRequestServiceImpl(repository, materialRepository,
            categoryService, currentUserService, events);

    private final User admin = user();

    @BeforeEach
    void setUp() {
        when(currentUserService.getCurrentUser()).thenReturn(admin);
    }

    @Test
    void createSavesTrimmedNameAndNotifies() {
        var response = service.create(new TopicRequestCreateRequest(" Охота ", "ru", " ", null));

        assertThat(response.name()).isEqualTo("Охота");
        assertThat(response.comment()).isNull();
        assertThat(response.status()).isEqualTo(TopicRequestStatus.NEW);
        verify(events).publishEvent(any(TopicRequestEvent.class));
    }

    @Test
    void sameTopicCannotBeRequestedTwice() {
        when(repository.existsByRequestedBy_IdAndStatusAndNameIgnoreCase(admin.getId(), TopicRequestStatus.NEW, "Охота"))
                .thenReturn(true);

        assertThatThrownBy(() -> service.create(new TopicRequestCreateRequest("Охота", "ru", null, null)))
                .isInstanceOf(ConflictException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void foreignMaterialIsRejected() {
        Material material = new Material();
        material.setId(UUID.randomUUID());
        material.setCreatedBy(user());
        when(materialRepository.findById(material.getId())).thenReturn(Optional.of(material));

        assertThatThrownBy(() -> service.create(
                new TopicRequestCreateRequest("Охота", "ru", null, material.getId())))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void approveCreatesVisibleCategory() {
        TopicRequest request = request(TopicRequestStatus.NEW);

        service.approve(request.getId(), category(false));

        ArgumentCaptor<CategorySaveRequest> saved = ArgumentCaptor.forClass(CategorySaveRequest.class);
        verify(categoryService).create(saved.capture());
        assertThat(saved.getValue().visible()).isTrue();
        assertThat(request.getStatus()).isEqualTo(TopicRequestStatus.ADDED);
        verify(events).publishEvent(new TopicRequestEvent(request.getId()));
    }

    @Test
    void declineKeepsReason() {
        TopicRequest request = request(TopicRequestStatus.NEW);

        service.decline(request.getId(), " Есть похожая тема ");

        assertThat(request.getStatus()).isEqualTo(TopicRequestStatus.DECLINED);
        assertThat(request.getDeclineReason()).isEqualTo("Есть похожая тема");
        verify(events).publishEvent(new TopicRequestEvent(request.getId()));
    }

    @Test
    void resolvedRequestCannotBeAnsweredAgain() {
        TopicRequest request = request(TopicRequestStatus.DECLINED);

        assertThatThrownBy(() -> service.approve(request.getId(), category(true)))
                .isInstanceOf(ConflictException.class);
        verifyNoInteractions(categoryService, events);
    }

    private TopicRequest request(TopicRequestStatus status) {
        TopicRequest request = new TopicRequest();
        request.setId(UUID.randomUUID());
        request.setName("Охота");
        request.setStatus(status);
        request.setRequestedBy(admin);
        when(repository.findForUpdate(request.getId())).thenReturn(Optional.of(request));
        return request;
    }

    private static CategorySaveRequest category(boolean visible) {
        return new CategorySaveRequest("hunting", Map.of("ky", "Аңчылык", "ru", "Охота", "en", "Hunting"), null, visible);
    }

    private static User user() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setUsername("admin");
        return user;
    }
}
