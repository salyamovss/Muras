package com.library.muras.notification.service;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.dal.enums.Role;
import com.library.muras.auth.dal.repository.UserRepository;
import com.library.muras.auth.service.impl.CurrentUserService;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.notification.dto.request.MessageRequest;
import com.library.muras.notification.dto.response.MessageResponse;
import com.library.muras.notification.service.impl.MessageServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MessageServiceImplTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final CurrentUserService currentUserService = mock(CurrentUserService.class);
    private final EmailService emailService = mock(EmailService.class);
    private final MessageServiceImpl service = new MessageServiceImpl(userRepository, currentUserService, emailService);

    private User admin;
    private User superAdmin;

    @BeforeEach
    void setUp() {
        admin = user(Role.ADMIN, "aibek@muras.kg");
        superAdmin = user(Role.SUPERADMIN, "aigine@muras.kg");
        when(userRepository.findAllByRoleAndEnabledTrue(Role.SUPERADMIN)).thenReturn(List.of(superAdmin));
    }

    private User user(Role role, String email) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setUsername(role.name().toLowerCase());
        user.setFullName(role == Role.ADMIN ? "Айбек" : "Айгине");
        user.setEmail(email);
        user.setRole(role);
        return user;
    }

    private EmailMessage sentMessage() {
        ArgumentCaptor<EmailMessage> captor = ArgumentCaptor.forClass(EmailMessage.class);
        verify(emailService).send(captor.capture());
        return captor.getValue();
    }

    @Test
    void adminWritesToAllSuperadminsByDefault() {
        when(currentUserService.getCurrentUser()).thenReturn(admin);

        MessageResponse response = service.send(new MessageRequest(null, "Вопрос", "Как оформить источник?"));

        EmailMessage message = sentMessage();
        assertThat(message.to()).containsExactly("aigine@muras.kg");
        assertThat(message.replyTo()).isEqualTo("aibek@muras.kg");
        assertThat(message.text()).startsWith("Как оформить источник?").contains("Айбек (aibek@muras.kg)");
        assertThat(response.sentTo()).containsExactly(superAdmin.getId());
    }

    @Test
    void adminCannotWriteToAnotherAdmin() {
        User other = user(Role.ADMIN, "other@muras.kg");
        when(currentUserService.getCurrentUser()).thenReturn(admin);
        when(userRepository.findAllById(Set.of(other.getId()))).thenReturn(List.of(other));

        assertThatThrownBy(() -> service.send(new MessageRequest(Set.of(other.getId()), "Тема", "Текст")))
                .isInstanceOf(BadRequestException.class);
        verify(emailService, never()).send(any());
    }

    @Test
    void superadminWritesToChosenAdmin() {
        when(currentUserService.getCurrentUser()).thenReturn(superAdmin);
        when(userRepository.findAllById(Set.of(admin.getId()))).thenReturn(List.of(admin));

        service.send(new MessageRequest(Set.of(admin.getId()), "Замечания", "Поправьте описание"));

        EmailMessage message = sentMessage();
        assertThat(message.to()).containsExactly("aibek@muras.kg");
        assertThat(message.replyTo()).isEqualTo("aigine@muras.kg");
    }

    @Test
    void superadminMustChooseRecipients() {
        when(currentUserService.getCurrentUser()).thenReturn(superAdmin);

        assertThatThrownBy(() -> service.send(new MessageRequest(Set.of(), "Тема", "Текст")))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void recipientsWithoutEmailAreReported() {
        User noEmail = user(Role.ADMIN, null);
        when(currentUserService.getCurrentUser()).thenReturn(superAdmin);
        when(userRepository.findAllById(Set.of(admin.getId(), noEmail.getId()))).thenReturn(List.of(admin, noEmail));

        MessageResponse response = service.send(
                new MessageRequest(Set.of(admin.getId(), noEmail.getId()), "Тема", "Текст"));

        assertThat(response.sentTo()).containsExactly(admin.getId());
        assertThat(response.withoutEmail()).containsExactly(noEmail.getId());
    }

    @Test
    void disabledRecipientIsRejected() {
        admin.setEnabled(false);
        when(currentUserService.getCurrentUser()).thenReturn(superAdmin);
        when(userRepository.findAllById(Set.of(admin.getId()))).thenReturn(List.of(admin));

        assertThatThrownBy(() -> service.send(new MessageRequest(Set.of(admin.getId()), "Тема", "Текст")))
                .isInstanceOf(BadRequestException.class);
    }
}
