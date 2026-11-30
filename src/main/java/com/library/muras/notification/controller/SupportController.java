package com.library.muras.notification.controller;

import com.library.muras.notification.dto.request.SupportMessageRequest;
import com.library.muras.notification.dto.request.SupportSettingsRequest;
import com.library.muras.notification.dto.response.SupportSettingsResponse;
import com.library.muras.notification.service.SupportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class SupportController {

    private final SupportService supportService;

    @PostMapping("/api/v1/public/support-messages")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void send(@Valid @RequestBody SupportMessageRequest request) {
        supportService.send(request);
    }

    @GetMapping("/api/v1/settings/support")
    public SupportSettingsResponse getSettings() {
        return supportService.getSettings();
    }

    @PutMapping("/api/v1/settings/support")
    public SupportSettingsResponse updateSettings(@Valid @RequestBody SupportSettingsRequest request) {
        return supportService.updateSettings(request);
    }
}
