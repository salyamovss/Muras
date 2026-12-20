package com.library.muras.notification.service.impl;

import com.library.muras.notification.dto.request.SiteContactsRequest;
import com.library.muras.notification.dto.response.SiteContactsResponse;
import com.library.muras.notification.entity.SiteSetting;
import com.library.muras.notification.repository.SiteSettingRepository;
import com.library.muras.notification.service.SiteContactsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

// Контакты в подвале и на странице «Контакты». Почта общая с почтой для обращений (support.email)
@Service
@RequiredArgsConstructor
public class SiteContactsServiceImpl implements SiteContactsService {

    private final SiteSettingRepository settingRepository;

    @Override
    @Transactional(readOnly = true)
    public SiteContactsResponse get() {
        return new SiteContactsResponse(
                read(SiteSetting.SUPPORT_EMAIL),
                read(SiteSetting.CONTACTS_PHONE),
                new SiteContactsResponse.Address(address("ky"), address("ru"), address("en")));
    }

    @Override
    @Transactional
    public SiteContactsResponse update(SiteContactsRequest request) {
        write(SiteSetting.SUPPORT_EMAIL, request.email());
        write(SiteSetting.CONTACTS_PHONE, request.phone());
        SiteContactsRequest.Address address = request.address();
        write(SiteSetting.CONTACTS_ADDRESS_PREFIX + "ky", address == null ? null : address.ky());
        write(SiteSetting.CONTACTS_ADDRESS_PREFIX + "ru", address == null ? null : address.ru());
        write(SiteSetting.CONTACTS_ADDRESS_PREFIX + "en", address == null ? null : address.en());
        return get();
    }

    private String address(String language) {
        return read(SiteSetting.CONTACTS_ADDRESS_PREFIX + language);
    }

    private String read(String key) {
        return settingRepository.findById(key)
                .map(SiteSetting::getValue)
                .filter(value -> !value.isBlank())
                .orElse(null);
    }

    private void write(String key, String value) {
        SiteSetting setting = settingRepository.findById(key).orElseGet(() -> new SiteSetting(key));
        setting.setValue(value == null || value.isBlank() ? null : value.strip());
        setting.setUpdatedAt(Instant.now());
        settingRepository.save(setting);
    }
}
