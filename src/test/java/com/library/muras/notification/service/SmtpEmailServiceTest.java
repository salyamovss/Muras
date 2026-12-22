package com.library.muras.notification.service;

import com.library.muras.notification.config.MailProperties;
import com.library.muras.notification.service.impl.SmtpEmailService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.List;
import java.util.Properties;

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
        assertThat(mails[0].getSubject()).isEqualTo("[Aigine Heritage] Тема");
    }

    @Test
    void subjectCannotAddHeaders() {
        service(true).send(new EmailMessage(List.of("a@muras.kg"), "Тема\r\nBcc: x@evil.test", "Текст"));

        ArgumentCaptor<SimpleMailMessage[]> captor = ArgumentCaptor.forClass(SimpleMailMessage[].class);
        verify(mailSender).send(captor.capture());
        assertThat(captor.getValue()[0].getSubject()).isEqualTo("[Aigine Heritage] Тема Bcc: x@evil.test");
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

    @Test
    void attachesFilesToEachMail() throws Exception {
        when(mailSender.createMimeMessage()).thenAnswer(i -> new MimeMessage(Session.getInstance(new Properties())));

        service(true).send(new EmailMessage(List.of("a@muras.kg", "b@muras.kg"), "Тема", "Текст", "admin@muras.kg",
                List.of(new EmailAttachment("Отчёт.pdf", "application/pdf", new byte[]{1, 2, 3}))));

        ArgumentCaptor<MimeMessage[]> captor = ArgumentCaptor.forClass(MimeMessage[].class);
        verify(mailSender).send(captor.capture());
        MimeMessage[] mails = captor.getValue();
        assertThat(mails).hasSize(2);
        assertThat(mails[1].getAllRecipients()).extracting(Object::toString).containsExactly("b@muras.kg");
        assertThat(mails[0].getSubject()).isEqualTo("[Aigine Heritage] Тема");
        assertThat(mails[0].getReplyTo()[0].toString()).isEqualTo("admin@muras.kg");
        mails[0].saveChanges();
        Multipart content = (Multipart) mails[0].getContent();
        assertThat(content.getCount()).isEqualTo(2);
        assertThat(content.getBodyPart(1).getFileName()).isEqualTo("Отчёт.pdf");
    }
}
