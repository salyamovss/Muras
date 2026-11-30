package com.library.muras.notification.service;

import java.util.List;

public record EmailMessage(List<String> to, String subject, String text, String replyTo,
                           List<EmailAttachment> attachments) {

    public EmailMessage(List<String> to, String subject, String text, String replyTo) {
        this(to, subject, text, replyTo, List.of());
    }

    public EmailMessage(List<String> to, String subject, String text) {
        this(to, subject, text, null);
    }
}
