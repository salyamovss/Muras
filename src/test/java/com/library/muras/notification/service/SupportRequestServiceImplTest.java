package com.library.muras.notification.service;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.service.impl.CurrentUserService;
import com.library.muras.notification.dto.request.SupportReplyRequest;
import com.library.muras.notification.dto.response.SupportRequestResponse;
import com.library.muras.notification.entity.SupportRequest;
import com.library.muras.notification.entity.SupportRequestStatus;
import com.library.muras.notification.repository.SupportRequestRepository;
import com.library.muras.notification.service.impl.SupportRequestServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SupportRequestServiceImplTest {

    private final SupportRequestRepository repository = mock(SupportRequestRepository.class);
    private final CurrentUserService currentUserService = mock(CurrentUserService.class);
    private final EmailService emailService = mock(EmailService.class);
    private final SupportRequestServiceImpl service =
            new SupportRequestServiceImpl(repository, currentUserService, emailService);

    private SupportRequest request;

    @BeforeEach
    void setUp() {
        request = new SupportRequest();
        request.setId(UUID.randomUUID());
        request.setName("Асель");
        request.setEmail("asel@mail.kg");
        request.setMessage("Хочу передать фотографии.\nИх около сорока.");
        request.setCreatedAt(Instant.parse("2026-11-30T10:00:00Z"));
        when(repository.findById(request.getId())).thenReturn(Optional.of(request));

        User superAdmin = new User();
        superAdmin.setUsername("aigine");
        superAdmin.setEmail("aigine@muras.kg");
        when(currentUserService.getCurrentUser()).thenReturn(superAdmin);
    }

    @Test
    void replySendsFilesToVisitorAndClosesRequest() {
        EmailAttachment file = new EmailAttachment("dogovor.pdf", "application/pdf", new byte[]{1});

        SupportRequestResponse response = service.reply(request.getId(),
                new SupportReplyRequest("Ответ на обращение", "Спасибо, пришлите сканы."), List.of(file));

        ArgumentCaptor<EmailMessage> captor = ArgumentCaptor.forClass(EmailMessage.class);
        verify(emailService).send(captor.capture());
        EmailMessage mail = captor.getValue();
        assertThat(mail.to()).containsExactly("asel@mail.kg");
        assertThat(mail.replyTo()).isEqualTo("aigine@muras.kg");
        assertThat(mail.attachments()).containsExactly(file);
        assertThat(mail.text()).contains("Спасибо, пришлите сканы.", "> Хочу передать фотографии.", "> Их около сорока.");

        assertThat(response.status()).isEqualTo(SupportRequestStatus.PROCESSED);
        assertThat(response.replies()).singleElement()
                .satisfies(reply -> assertThat(reply.attachmentNames()).containsExactly("dogovor.pdf"));
    }

    @Test
    void smtpFailureIsReported() {
        doThrow(new MailSendException("down")).when(emailService).send(any());

        assertThatThrownBy(() -> service.reply(request.getId(),
                new SupportReplyRequest("Ответ", "Текст"), List.of())).isInstanceOf(MailSendException.class);
    }

    @Test
    void canReopen() {
        request.markProcessed();

        assertThat(service.setStatus(request.getId(), SupportRequestStatus.NEW).processedAt()).isNull();
    }
}
