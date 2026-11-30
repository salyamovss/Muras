package com.library.muras.notification.service.impl;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.dal.enums.Role;
import com.library.muras.auth.dal.repository.UserRepository;
import com.library.muras.notification.config.MailProperties;
import com.library.muras.notification.config.SupportProperties;
import com.library.muras.notification.dto.request.SupportMessageRequest;
import com.library.muras.notification.dto.request.SupportSettingsRequest;
import com.library.muras.notification.dto.response.SupportSettingsResponse;
import com.library.muras.notification.entity.SiteSetting;
import com.library.muras.notification.entity.SupportRequest;
import com.library.muras.notification.repository.SiteSettingRepository;
import com.library.muras.notification.repository.SupportRequestRepository;
import com.library.muras.notification.service.EmailMessage;
import com.library.muras.notification.service.EmailService;
import com.library.muras.notification.service.SupportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

// Обращения посетителей со страницы «Поддержать проект».
// Получатель уведомления: адрес из настроек суперадмина, иначе SUPPORT_EMAIL, иначе все суперадмины с почтой.
@Slf4j
@Service
@RequiredArgsConstructor
public class SupportServiceImpl implements SupportService {

    private static final Map<String, String> LANGUAGE_NAMES = Map.of(
            "ky", "кыргызский", "ru", "русский", "en", "английский");

    private final SiteSettingRepository settingRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final SupportProperties properties;
    private final SupportRequestRepository requestRepository;
    private final MailProperties mailProperties;

    // обращение всегда сохраняется в админке, письмо на почту проекта - только уведомление о нём
    @Override
    @Transactional
    public void send(SupportMessageRequest request) {
        if (request.website() != null && !request.website().isBlank()) {
            log.info("Support message dropped by honeypot");
            return;
        }

        SupportRequest saved = new SupportRequest();
        saved.setName(singleLine(request.name()));
        saved.setEmail(request.email().trim());
        saved.setMessage(request.message().strip());
        saved.setLanguage(request.language());
        saved = requestRepository.save(saved);

        List<String> recipients = recipients();
        if (recipients.isEmpty()) {
            log.warn("Support request {} saved, no mailbox to notify", saved.getId());
            return;
        }
        try {
            emailService.send(new EmailMessage(
                    recipients,
                    "Обращение с сайта: " + saved.getName(),
                    text(saved),
                    saved.getEmail()));
        } catch (MailException e) {
            log.error("Support request {} saved, but the notification was not sent", saved.getId(), e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public SupportSettingsResponse getSettings() {
        return toResponse(storedEmail());
    }

    @Override
    @Transactional
    public SupportSettingsResponse updateSettings(SupportSettingsRequest request) {
        String email = blankToNull(request.email());
        SiteSetting setting = settingRepository.findById(SiteSetting.SUPPORT_EMAIL)
                .orElseGet(() -> new SiteSetting(SiteSetting.SUPPORT_EMAIL));
        setting.setValue(email == null ? null : email.trim());
        setting.setUpdatedAt(Instant.now());
        settingRepository.save(setting);
        return toResponse(setting.getValue());
    }

    private List<String> recipients() {
        String configured = storedEmail();
        if (configured == null) {
            configured = blankToNull(properties.email());
        }
        if (configured != null) {
            return List.of(configured.trim());
        }
        return userRepository.findAllByRoleAndEnabledTrue(Role.SUPERADMIN).stream()
                .map(User::getEmail)
                .filter(Objects::nonNull)
                .toList();
    }

    private String storedEmail() {
        return settingRepository.findById(SiteSetting.SUPPORT_EMAIL)
                .map(SiteSetting::getValue)
                .map(SupportServiceImpl::blankToNull)
                .orElse(null);
    }

    private SupportSettingsResponse toResponse(String email) {
        return new SupportSettingsResponse(email, blankToNull(properties.email()), recipients());
    }

    private String text(SupportRequest request) {
        String language = request.getLanguage() == null
                ? "не указан"
                : LANGUAGE_NAMES.getOrDefault(request.getLanguage(), "не указан");
        return """
                Новое обращение со страницы «Поддержать проект».

                Имя: %s
                Email: %s
                Язык сайта: %s

                %s

                Ответить можно из почты («Ответить») или в админке: %s
                """.formatted(request.getName(), request.getEmail(), language, request.getMessage(),
                mailProperties.adminUrl() + "/support-requests/" + request.getId());
    }

    private static String singleLine(String value) {
        return value.replaceAll("[\\r\\n]+", " ").strip();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
