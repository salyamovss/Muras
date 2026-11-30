package com.library.muras.notification.service;

import com.library.muras.notification.dto.request.MessageRequest;
import com.library.muras.notification.dto.response.MessageResponse;
import com.library.muras.notification.dto.response.RecipientResponse;

import java.util.List;

public interface MessageService {
    MessageResponse send(MessageRequest request);

    MessageResponse send(MessageRequest request, List<EmailAttachment> attachments);

    List<RecipientResponse> getRecipients();
}
