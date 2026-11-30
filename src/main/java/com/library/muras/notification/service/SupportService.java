package com.library.muras.notification.service;

import com.library.muras.notification.dto.request.SupportMessageRequest;
import com.library.muras.notification.dto.request.SupportSettingsRequest;
import com.library.muras.notification.dto.response.SupportSettingsResponse;

public interface SupportService {
    void send(SupportMessageRequest request);

    SupportSettingsResponse getSettings();

    SupportSettingsResponse updateSettings(SupportSettingsRequest request);
}
