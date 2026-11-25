package com.library.muras.notification.service;

import com.library.muras.notification.config.MailProperties;
import com.library.muras.notification.service.impl.SmtpEmailService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class SmtpEmailServiceTest {

    private final JavaMailSender mailSender = mock(JavaMailSender.class);

    private SmtpEmailService service(boolean enabled) {
        return new SmtpEmailService(mailSender, new MailProperties(enabled, "no-reply@muras.kg", "http://admin"));
    }

    @Test
    void sendsSeparateMailToEachRecipient() {
        service(true).send(new EmailMessage(List.of("a@muras.kg", "b@muras.kg"), "Тема", "Текст", "admin@muras.kg"));

        ArgumentCaptor<SimpleMailMessage[]> captor = ArgumentCaptor.forClass(SimpleMailMessage[].class);
        verify(mailSender).send(captor.capture());
        SimpleMailMessage[] mails = captor.getValue();
        assertThat(mails).hasSize(2);
        assertThat(mails[0].getTo()).containsExactly("a@muras.kg");
        assertThat(mails[1].getTo()).containsExactly("b@muras.kg");
        assertThat(mails[0].getFrom()).isEqualTo("no-reply@muras.kg");
        assertThat(mails[0].getReplyTo()).isEqualTo("admin@muras.kg");
        assertThat(mails[0].getSubject()).isEqualTo("[Мурас] Тема");
    }

    @Test
    void subjectCannotAddHeaders() {
        service(true).send(new EmailMessage(List.of("a@muras.kg"), "Тема\r\nBcc: x@evil.test", "Текст"));

        ArgumentCaptor<SimpleMailMessage[]> captor = ArgumentCaptor.forClass(SimpleMailMessage[].class);
        verify(mailSender).send(captor.capture());
        assertThat(captor.getValue()[0].getSubject()).isEqualTo("[Мурас] Тема Bcc: x@evil.test");
    }

    @Test
    void doesNothingWhenMailIsDisabled() {
        service(false).send(new EmailMessage(List.of("a@muras.kg"), "Тема", "Текст"));

        verifyNoInteractions(mailSender);
    }

    @Test
    void doesNothingWithoutRecipients() {
        service(true).send(new EmailMessage(List.of(), "Тема", "Текст"));

        verifyNoInteractions(mailSender);
    }
}
