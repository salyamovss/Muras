package com.library.muras.notification.service;

import com.library.muras.notification.dto.request.SupportReplyRequest;
import com.library.muras.notification.entity.SupportRequestStatus;
import com.library.muras.notification.dto.response.SupportRequestResponse;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.UUID;

public interface SupportRequestService {
    Page<SupportRequestResponse> list(SupportRequestStatus status, int page, int size);

    SupportRequestResponse get(UUID id);

    long countNew();

    SupportRequestResponse setStatus(UUID id, SupportRequestStatus status);

    SupportRequestResponse reply(UUID id, SupportReplyRequest request, List<EmailAttachment> attachments);

    void delete(UUID id);
}
