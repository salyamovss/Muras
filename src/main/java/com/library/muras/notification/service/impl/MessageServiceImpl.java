package com.library.muras.notification.service.impl;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.dal.enums.Role;
import com.library.muras.auth.dal.repository.UserRepository;
import com.library.muras.auth.service.impl.CurrentUserService;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.ErrorCode;
import com.library.muras.notification.dto.request.MessageRequest;
import com.library.muras.notification.dto.response.MessageResponse;
import com.library.muras.notification.dto.response.RecipientResponse;
import com.library.muras.notification.service.EmailAttachment;
import com.library.muras.notification.service.EmailMessage;
import com.library.muras.notification.service.EmailService;
import com.library.muras.notification.service.MessageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

// переписка между админами и суперадминами идёт обычной почтой:
// reply-to указывает на отправителя, так что ответить можно прямо из почтового ящика
@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {

    private final UserRepository userRepository;
    private final CurrentUserService currentUserService;
    private final EmailService emailService;

    @Override
    @Transactional(readOnly = true)
    public MessageResponse send(MessageRequest request) {
        return send(request, List.of());
    }

    @Override
    @Transactional(readOnly = true)
    public MessageResponse send(MessageRequest request, List<EmailAttachment> attachments) {
        User sender = currentUserService.getCurrentUser();
        List<User> recipients = resolveRecipients(sender, request.recipientIds());

        List<User> reachable = recipients.stream().filter(u -> u.getEmail() != null).toList();
        if (reachable.isEmpty()) {
            throw new BadRequestException(ErrorCode.RECIPIENTS_WITHOUT_EMAIL, "None of the recipients has an email");
        }

        emailService.send(new EmailMessage(
                reachable.stream().map(User::getEmail).toList(),
                request.subject().trim(),
                withSignature(request.text(), sender),
                sender.getEmail(),
                attachments));

        return new MessageResponse(
                reachable.stream().map(User::getId).toList(),
                recipients.stream().filter(u -> u.getEmail() == null).map(User::getId).toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<RecipientResponse> getRecipients() {
        User sender = currentUserService.getCurrentUser();
        List<User> users = sender.getRole() == Role.SUPERADMIN
                ? userRepository.findAllByEnabledTrueAndIdNot(sender.getId())
                : userRepository.findAllByRoleAndEnabledTrue(Role.SUPERADMIN);
        return users.stream()
                .map(u -> new RecipientResponse(u.getId(), u.getUsername(), u.getFullName(), u.getRole(),
                        u.getEmail() != null))
                .toList();
    }

    private List<User> resolveRecipients(User sender, Set<UUID> ids) {
        boolean noIds = ids == null || ids.isEmpty();
        if (sender.getRole() != Role.SUPERADMIN) {
            if (noIds) {
                return userRepository.findAllByRoleAndEnabledTrue(Role.SUPERADMIN);
            }
            List<User> users = findActive(ids);
            if (users.stream().anyMatch(u -> u.getRole() != Role.SUPERADMIN)) {
                throw new BadRequestException(ErrorCode.RECIPIENTS_ONLY_SUPERADMINS, "Admins can write only to superadmins");
            }
            return users;
        }
        if (noIds) {
            throw new BadRequestException(ErrorCode.RECIPIENTS_REQUIRED, "Choose at least one recipient");
        }
        return findActive(ids);
    }

    private List<User> findActive(Set<UUID> ids) {
        List<User> users = userRepository.findAllById(ids).stream().filter(User::isEnabled).toList();
        if (users.size() != ids.size()) {
            throw new BadRequestException(ErrorCode.RECIPIENTS_NOT_FOUND, "Some recipients were not found or are disabled");
        }
        return users;
    }

    private String withSignature(String text, User sender) {
        String from = sender.displayName();
        String contact = sender.getEmail() == null ? "" : " (" + sender.getEmail() + ")";
        return text.trim() + "\n\n---\nОтправлено через панель Aigine Heritage: " + from + contact;
    }
}
