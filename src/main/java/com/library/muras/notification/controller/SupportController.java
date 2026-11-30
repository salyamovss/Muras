package com.library.muras.notification.controller;

import com.library.muras.notification.dto.request.SupportMessageRequest;
import com.library.muras.notification.dto.request.SupportSettingsRequest;
import com.library.muras.notification.dto.response.SupportPageResponse;
import com.library.muras.notification.dto.response.SupportSettingsResponse;
import com.library.muras.notification.service.SupportQrService;
import com.library.muras.notification.service.SupportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;

@RestController
@RequiredArgsConstructor
public class SupportController {

    private final SupportService supportService;
    private final SupportQrService qrService;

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

    @GetMapping("/api/v1/public/support")
    public SupportPageResponse getPage() {
        return qrService.getPage();
    }

    @GetMapping("/api/v1/public/support/qr")
    public ResponseEntity<byte[]> getQr() {
        SupportQrService.QrImage image = qrService.getQr();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePublic())
                .body(image.content());
    }

    @PutMapping(path = "/api/v1/settings/support/qr", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public SupportPageResponse uploadQr(@RequestParam("file") MultipartFile file) {
        return qrService.upload(file);
    }

    @DeleteMapping("/api/v1/settings/support/qr")
    public SupportPageResponse deleteQr() {
        return qrService.delete();
    }
}
