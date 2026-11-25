package com.library.muras.notification.service;

import java.util.List;

public record EmailMessage(List<String> to, String subject, String text, String replyTo) {

    public EmailMessage(List<String> to, String subject, String text) {
        this(to, subject, text, null);
    }
}
