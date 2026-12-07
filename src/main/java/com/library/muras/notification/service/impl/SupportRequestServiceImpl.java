package com.library.muras.notification.service.impl;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.service.impl.CurrentUserService;
import com.library.muras.catalog.exception.ErrorCode;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.common.Pages;
import com.library.muras.notification.dto.request.SupportReplyRequest;
import com.library.muras.notification.dto.response.SupportReplyResponse;
import com.library.muras.notification.dto.response.SupportRequestResponse;
import com.library.muras.notification.entity.SupportReply;
import com.library.muras.notification.entity.SupportRequest;
import com.library.muras.notification.entity.SupportRequestStatus;
import com.library.muras.notification.repository.SupportRequestRepository;
import com.library.muras.notification.service.EmailAttachment;
import com.library.muras.notification.service.EmailMessage;
import com.library.muras.notification.service.EmailService;
import com.library.muras.notification.service.SupportRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SupportRequestServiceImpl implements SupportRequestService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
            .withZone(ZoneId.of("Asia/Bishkek"));

    private final SupportRequestRepository repository;
    private final CurrentUserService currentUserService;
    private final EmailService emailService;

    @Override
    @Transactional(readOnly = true)
    public Page<SupportRequestResponse> list(SupportRequestStatus status, int page, int size) {
        var pageable = Pages.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<SupportRequest> found = status == null
                ? repository.findAll(pageable)
                : repository.findByStatus(status, pageable);
        return found.map(request -> toResponse(request, false));
    }

    @Override
    @Transactional(readOnly = true)
    public SupportRequestResponse get(UUID id) {
        return toResponse(find(id), true);
    }

    @Override
    @Transactional(readOnly = true)
    public long countNew() {
        return repository.countByStatus(SupportRequestStatus.NEW);
    }

    @Override
    @Transactional
    public SupportRequestResponse setStatus(UUID id, SupportRequestStatus status) {
        SupportRequest request = find(id);
        if (status == SupportRequestStatus.PROCESSED) {
            request.markProcessed();
        } else {
            request.reopen();
        }
        return toResponse(request, true);
    }

    // письмо уходит посетителю сразу; если SMTP не ответил, ответ не сохраняется и статус не меняется
    @Override
    @Transactional
    public SupportRequestResponse reply(UUID id, SupportReplyRequest body, List<EmailAttachment> attachments) {
        SupportRequest request = find(id);
        User sender = currentUserService.getCurrentUser();

        SupportReply reply = new SupportReply();
        reply.setRequest(request);
        reply.setSubject(body.subject().strip());
        reply.setText(body.text().strip());
        reply.setSentBy(sender);
        if (!attachments.isEmpty()) {
            reply.setAttachmentNames(String.join("\n", attachments.stream().map(EmailAttachment::fileName).toList()));
        }
        request.getReplies().add(reply);
        request.markProcessed();
        repository.saveAndFlush(request);

        emailService.send(new EmailMessage(
                List.of(request.getEmail()),
                reply.getSubject(),
                withQuote(reply.getText(), request),
                sender.getEmail(),
                attachments));

        return toResponse(request, true);
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        repository.delete(find(id));
    }

    private SupportRequest find(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.SUPPORT_REQUEST_NOT_FOUND, "Support request not found"));
    }

    private static String withQuote(String text, SupportRequest request) {
        String quoted = request.getMessage().lines().map(line -> "> " + line).reduce((a, b) -> a + "\n" + b).orElse("");
        return text + "\n\n---\n" + DATE.format(request.getCreatedAt()) + ", " + request.getName() + ":\n" + quoted + "\n";
    }

    private static SupportRequestResponse toResponse(SupportRequest request, boolean withReplies) {
        List<SupportReplyResponse> replies = withReplies
                ? request.getReplies().stream().map(SupportRequestServiceImpl::toReply).toList()
                : List.of();
        return new SupportRequestResponse(request.getId(), request.getName(), request.getEmail(),
                request.getMessage(), request.getLanguage(), request.getStatus(), request.getCreatedAt(),
                request.getProcessedAt(), request.getReplies().size(), replies);
    }

    private static SupportReplyResponse toReply(SupportReply reply) {
        List<String> names = reply.getAttachmentNames() == null ? List.of()
                : Arrays.asList(reply.getAttachmentNames().split("\n"));
        User sender = reply.getSentBy();
        String sentBy = sender == null ? null
                : sender.getFullName() != null ? sender.getFullName() : sender.getUsername();
        return new SupportReplyResponse(reply.getId(), reply.getSubject(), reply.getText(), names, sentBy,
                reply.getSentAt());
    }
}
