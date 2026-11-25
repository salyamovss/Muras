package com.library.muras.notification.service.impl;

import com.library.muras.notification.config.MailProperties;
import com.library.muras.notification.service.EmailMessage;
import com.library.muras.notification.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class SmtpEmailService implements EmailService {

    private static final String SUBJECT_PREFIX = "[Мурас] ";

    private final JavaMailSender mailSender;
    private final MailProperties properties;

    @Override
    public void send(EmailMessage message) {
        if (message.to().isEmpty()) {
            log.warn("No recipients for \"{}\", nothing to send", message.subject());
            return;
        }
        if (!properties.enabled()) {
            log.info("Mail is disabled, skipping \"{}\" to {}", message.subject(), message.to());
            return;
        }

        // каждому получателю отдельное письмо, чтобы не раскрывать чужие адреса
        SimpleMailMessage[] mails = message.to().stream()
                .map(address -> toMail(address, message))
                .toArray(SimpleMailMessage[]::new);
        mailSender.send(mails);
    }

    private SimpleMailMessage toMail(String address, EmailMessage message) {
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(properties.from());
        mail.setTo(address);
        mail.setSubject(SUBJECT_PREFIX + singleLine(message.subject()));
        mail.setText(message.text());
        if (message.replyTo() != null) {
            mail.setReplyTo(message.replyTo());
        }
        return mail;
    }

    // перевод строки в теме позволил бы дописать в письмо свои заголовки
    private static String singleLine(String subject) {
        return subject.replaceAll("[\\r\\n]+", " ").strip();
    }
}
