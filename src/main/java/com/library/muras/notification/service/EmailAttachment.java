package com.library.muras.notification.service;

public record EmailAttachment(String fileName, String contentType, byte[] content) {
}
