package com.library.muras.notification.service;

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
import com.library.muras.notification.service.impl.SupportServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SupportServiceImplTest {

    private final SiteSettingRepository settingRepository = mock(SiteSettingRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final EmailService emailService = mock(EmailService.class);
    private final SupportRequestRepository requestRepository = mock(SupportRequestRepository.class);

    private final SupportMessageRequest request = new SupportMessageRequest(
            "Асель\r\nBcc: spam@x.com", " asel@mail.kg ", "Хочу передать старые фотографии села.", "ky", null);

    @BeforeEach
    void setUp() {
        when(settingRepository.findById(SiteSetting.SUPPORT_EMAIL)).thenReturn(Optional.empty());
        when(userRepository.findAllByRoleAndEnabledTrue(Role.SUPERADMIN)).thenReturn(List.of());
        when(requestRepository.save(any())).thenAnswer(inv -> {
            SupportRequest saved = inv.getArgument(0);
            saved.setId(java.util.UUID.randomUUID());
            return saved;
        });
    }

    private SupportServiceImpl service(String envEmail) {
        return new SupportServiceImpl(settingRepository, userRepository, emailService, new SupportProperties(envEmail),
                requestRepository, new MailProperties(true, "no-reply@muras.kg", "https://muras.kg/admin"));
    }

    private EmailMessage sentMessage() {
        ArgumentCaptor<EmailMessage> captor = ArgumentCaptor.forClass(EmailMessage.class);
        verify(emailService).send(captor.capture());
        return captor.getValue();
    }

    private void storeEmail(String email) {
        SiteSetting setting = new SiteSetting(SiteSetting.SUPPORT_EMAIL);
        setting.setValue(email);
        when(settingRepository.findById(SiteSetting.SUPPORT_EMAIL)).thenReturn(Optional.of(setting));
    }

    @Test
    void sendsToEnvMailboxWithReplyToVisitor() {
        service("info@muras.kg").send(request);

        EmailMessage message = sentMessage();
        assertThat(message.to()).containsExactly("info@muras.kg");
        assertThat(message.replyTo()).isEqualTo("asel@mail.kg");
        assertThat(message.subject()).doesNotContain("\n").contains("Асель");
        assertThat(message.text()).contains("Хочу передать старые фотографии села.", "кыргызский");
    }

    @Test
    void settingFromAdminPanelWins() {
        storeEmail("support@muras.kg");

        service("info@muras.kg").send(request);

        assertThat(sentMessage().to()).containsExactly("support@muras.kg");
    }

    @Test
    void fallsBackToSuperadmins() {
        User superAdmin = new User();
        superAdmin.setEmail("aigine@muras.kg");
        User noEmail = new User();
        when(userRepository.findAllByRoleAndEnabledTrue(Role.SUPERADMIN)).thenReturn(List.of(superAdmin, noEmail));

        service("").send(request);

        assertThat(sentMessage().to()).containsExactly("aigine@muras.kg");
    }

    @Test
    void languageIsOptional() {
        service("info@muras.kg").send(new SupportMessageRequest(
                "Асель", "asel@mail.kg", "Хочу передать фотографии.", null, null));

        assertThat(sentMessage().text()).contains("не указан");
    }

    @Test
    void savedEvenWhenNobodyCanBeNotified() {
        service(null).send(request);

        verify(requestRepository).save(argThat(r -> r.getEmail().equals("asel@mail.kg") && !r.getName().contains("\n")));
        verify(emailService, never()).send(any());
    }

    @Test
    void smtpFailureDoesNotLoseTheRequest() {
        doThrow(new MailSendException("down")).when(emailService).send(any());

        service("info@muras.kg").send(request);

        verify(requestRepository).save(any());
    }

    @Test
    void notificationLinksToAdmin() {
        service("info@muras.kg").send(request);

        assertThat(sentMessage().text()).contains("https://muras.kg/admin/support-requests/");
    }

    @Test
    void honeypotDropsMessageSilently() {
        SupportMessageRequest bot = new SupportMessageRequest(
                "Bot", "bot@spam.com", "Cheap followers here!!!", "en", "http://spam.com");

        service("info@muras.kg").send(bot);

        verify(emailService, never()).send(any());
        verify(requestRepository, never()).save(any());
    }

    @Test
    void blankSettingResetsToDefault() {
        when(settingRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        SupportSettingsResponse response = service("info@muras.kg").updateSettings(new SupportSettingsRequest("  "));

        assertThat(response.email()).isNull();
        assertThat(response.defaultEmail()).isEqualTo("info@muras.kg");
        verify(settingRepository).save(argThat(s -> s.getValue() == null && s.getUpdatedAt() != null));
    }
}
