package com.library.muras.notification.controller;

import com.library.muras.notification.dto.request.SupportReplyRequest;
import com.library.muras.notification.dto.request.SupportStatusRequest;
import com.library.muras.notification.dto.response.SupportRequestResponse;
import com.library.muras.notification.entity.SupportRequestStatus;
import com.library.muras.notification.service.MessageAttachments;
import com.library.muras.notification.service.SupportRequestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/support-requests")
@RequiredArgsConstructor
public class SupportRequestController {

    private final SupportRequestService service;
    private final MessageAttachments attachments;

    @GetMapping
    public Page<SupportRequestResponse> list(@RequestParam(required = false) SupportRequestStatus status,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        return service.list(status, page, size);
    }

    @GetMapping("/new-count")
    public Map<String, Long> countNew() {
        return Map.of("count", service.countNew());
    }

    @GetMapping("/{id}")
    public SupportRequestResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PatchMapping("/{id}/status")
    public SupportRequestResponse setStatus(@PathVariable UUID id, @Valid @RequestBody SupportStatusRequest request) {
        return service.setStatus(id, request.status());
    }

    // ответ с файлами: часть reply в JSON, файлы в частях files
    @PostMapping(path = "/{id}/replies", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public SupportRequestResponse reply(@PathVariable UUID id,
                                        @Valid @RequestPart("reply") SupportReplyRequest request,
                                        @RequestPart(value = "files", required = false) List<MultipartFile> files) {
        return service.reply(id, request, attachments.read(files));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}
