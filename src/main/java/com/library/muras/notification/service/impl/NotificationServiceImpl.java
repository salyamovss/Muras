package com.library.muras.notification.service.impl;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.dal.enums.Role;
import com.library.muras.auth.dal.repository.UserRepository;
import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.entity.MaterialTranslation;
import com.library.muras.catalog.entity.ReviewRemark;
import com.library.muras.catalog.entity.TopicRequest;
import com.library.muras.catalog.enums.ReviewDecision;
import com.library.muras.catalog.enums.ReviewRequestType;
import com.library.muras.catalog.enums.TopicRequestStatus;
import com.library.muras.catalog.event.MaterialReviewEvent;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.ErrorCode;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.ReviewRemarkRepository;
import com.library.muras.catalog.repository.TopicRequestRepository;
import com.library.muras.notification.config.MailProperties;
import com.library.muras.notification.service.EmailMessage;
import com.library.muras.notification.service.EmailService;
import com.library.muras.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private static final Map<String, Integer> TITLE_LANGUAGE_ORDER = Map.of("ru", 0, "ky", 1, "en", 2);

    private static final Map<String, String> VERSION_NAMES = Map.of(
            "ky", "Кыргызская версия",
            "ru", "Русская версия",
            "en", "Английская версия",
            "original", "Версия на языке оригинала");

    private final UserRepository userRepository;
    private final MaterialRepository materialRepository;
    private final ReviewRemarkRepository remarkRepository;
    private final TopicRequestRepository topicRequestRepository;
    private final EmailService emailService;
    private final MailProperties mailProperties;

    @Override
    @Transactional(readOnly = true)
    public void notifyMaterialReview(MaterialReviewEvent event) {
        Material material = materialRepository.findById(event.materialId()).orElse(null);
        if (material == null) {
            log.warn("Material {} not found, notification skipped", event.materialId());
            return;
        }
        if (event.decision() == ReviewDecision.PENDING) {
            notifySuperAdmins(material, event);
        } else {
            notifyOwner(material, event);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public void notifyOriginalLanguageRequested(User admin, String languageName, String code, String comment) {
        StringBuilder text = new StringBuilder()
                .append(displayName(admin)).append(" просит добавить язык оригинала в справочник.\n\n")
                .append("Язык: ").append(languageName).append('\n');
        if (code != null) {
            text.append("Код: ").append(code).append('\n');
        }
        if (comment != null) {
            text.append("Комментарий: ").append(comment).append('\n');
        }
        text.append("\nДобавить язык можно в разделе «Справочники» панели администратора.");

        List<String> recipients = superAdminEmails();
        if (recipients.isEmpty()) {
            throw new BadRequestException(ErrorCode.SUPERADMINS_WITHOUT_EMAIL, "No superadmin has an email to receive the request");
        }
        emailService.send(new EmailMessage(recipients, "Запрос на новый язык оригинала",
                text.toString(), admin.getEmail()));
    }

    @Override
    @Transactional(readOnly = true)
    public void notifyTopicRequest(UUID requestId) {
        TopicRequest request = topicRequestRepository.findById(requestId).orElse(null);
        if (request == null) {
            log.warn("Topic request {} not found, notification skipped", requestId);
            return;
        }
        User admin = request.getRequestedBy();
        if (request.getStatus() == TopicRequestStatus.NEW) {
            StringBuilder text = new StringBuilder(displayName(admin))
                    .append(" просит добавить тему «").append(request.getName()).append("».\n");
            if (request.getMaterial() != null) {
                text.append("Материал: ").append(titleOf(request.getMaterial())).append('\n');
            }
            appendComment(text, "Комментарий", request.getComment());
            text.append("\nОтветить: ").append(mailProperties.adminUrl()).append("/dictionaries?tab=categories");
            emailService.send(new EmailMessage(superAdminEmails(), "Запрос на новую тему", text.toString(),
                    admin.getEmail()));
            return;
        }
        if (admin.getEmail() == null) {
            return;
        }
        boolean added = request.getStatus() == TopicRequestStatus.ADDED;
        StringBuilder text = new StringBuilder("Тема «").append(request.getName())
                .append(added ? "» добавлена, её можно выбрать в материале.\n" : "» не добавлена.\n");
        appendComment(text, "Причина", request.getDeclineReason());
        if (request.getMaterial() != null) {
            text.append('\n').append(materialLink(request.getMaterial()));
        }
        emailService.send(new EmailMessage(List.of(admin.getEmail()),
                added ? "Тема добавлена" : "Запрос на тему отклонён", text.toString()));
    }

    private void notifySuperAdmins(Material material, MaterialReviewEvent event) {
        User author = material.getCreatedBy();
        String title = titleOf(material);
        String subject;
        StringBuilder text = new StringBuilder();
        if (event.type() == ReviewRequestType.PUBLISH) {
            subject = "Новый материал на проверку";
            text.append(displayName(author)).append(" отправил(а) на проверку материал «").append(title).append("».\n");
        } else {
            subject = "Запрос на снятие материала";
            text.append(displayName(author)).append(" просит снять с публикации материал «").append(title).append("».\n");
            appendComment(text, "Причина", event.comment());
        }
        text.append('\n').append(materialLink(material));

        emailService.send(new EmailMessage(superAdminEmails(), subject, text.toString(),
                author == null ? null : author.getEmail()));
    }

    private void notifyOwner(Material material, MaterialReviewEvent event) {
        User owner = material.getCreatedBy();
        if (owner == null || owner.getEmail() == null) {
            log.info("Owner of material {} has no email, notification skipped", material.getId());
            return;
        }

        boolean approved = event.decision() == ReviewDecision.APPROVED;
        boolean publish = event.type() == ReviewRequestType.PUBLISH;
        String subject;
        String summary;
        if (publish && approved) {
            subject = "Материал опубликован";
            summary = "Материал «%s» одобрен и опубликован на сайте.";
        } else if (publish) {
            subject = "Материал возвращён на доработку";
            summary = "Материал «%s» возвращён на доработку.";
        } else if (approved && event.byReviewer()) {
            subject = "Материал снят с публикации";
            summary = "Суперадминистратор снял материал «%s» с сайта, он перенесён в архив.";
        } else if (approved) {
            subject = "Материал снят с публикации";
            summary = "Запрос одобрен: материал «%s» снят с сайта и перенесён в архив.";
        } else {
            subject = "Запрос на снятие отклонён";
            summary = "Запрос на снятие материала «%s» отклонён, материал остаётся на сайте.";
        }

        StringBuilder text = new StringBuilder(summary.formatted(titleOf(material))).append('\n');
        appendComment(text, "Комментарий", event.comment());
        if (publish && !approved) {
            appendRemarks(text, event.requestId());
        }
        text.append('\n').append(materialLink(material));

        emailService.send(new EmailMessage(List.of(owner.getEmail()), subject, text.toString()));
    }

    // замечания группируются по версиям; общие (без версии) идут первыми
    private void appendRemarks(StringBuilder text, UUID requestId) {
        if (requestId == null) {
            return;
        }
        List<ReviewRemark> remarks = remarkRepository.findAllByReviewRequestIdOrderByCreatedAt(requestId);
        if (remarks.isEmpty()) {
            return;
        }
        Map<String, List<ReviewRemark>> byVersion = remarks.stream().collect(Collectors.groupingBy(
                r -> r.getVersionCode() == null ? "" : r.getVersionCode(), LinkedHashMap::new, Collectors.toList()));

        text.append("\nЗамечания:\n");
        for (String version : List.of("", "ky", "ru", "en", "original")) {
            List<ReviewRemark> list = byVersion.get(version);
            if (list == null) {
                continue;
            }
            text.append('\n').append(version.isEmpty() ? "Общие" : VERSION_NAMES.get(version)).append(":\n");
            list.forEach(r -> text.append("- ").append(r.getText()).append('\n'));
        }
    }

    private List<String> superAdminEmails() {
        return userRepository.findAllByRoleAndEnabledTrue(Role.SUPERADMIN).stream()
                .map(User::getEmail)
                .filter(Objects::nonNull)
                .toList();
    }

    private String titleOf(Material material) {
        return material.getTranslations().stream()
                .filter(t -> TITLE_LANGUAGE_ORDER.containsKey(t.getLanguage().getCode()))
                .min(Comparator.comparing(t -> TITLE_LANGUAGE_ORDER.get(t.getLanguage().getCode())))
                .map(MaterialTranslation::getTitle)
                .orElse("без названия");
    }

    private String materialLink(Material material) {
        return "Открыть: " + mailProperties.adminUrl() + "/materials/" + material.getId();
    }

    private void appendComment(StringBuilder text, String label, String comment) {
        if (comment != null && !comment.isBlank()) {
            text.append(label).append(": ").append(comment).append('\n');
        }
    }

    private String displayName(User user) {
        return user == null ? "Администратор" : user.displayName();
    }
}
