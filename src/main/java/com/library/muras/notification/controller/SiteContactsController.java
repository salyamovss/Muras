package com.library.muras.notification.controller;

import com.library.muras.notification.dto.request.SiteContactsRequest;
import com.library.muras.notification.dto.response.SiteContactsResponse;
import com.library.muras.notification.service.SiteContactsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class SiteContactsController {

    private final SiteContactsService contactsService;

    @GetMapping("/api/v1/public/contacts")
    public SiteContactsResponse getPublic() {
        return contactsService.get();
    }

    @GetMapping("/api/v1/settings/contacts")
    public SiteContactsResponse get() {
        return contactsService.get();
    }

    @PutMapping("/api/v1/settings/contacts")
    public SiteContactsResponse update(@Valid @RequestBody SiteContactsRequest request) {
        return contactsService.update(request);
    }
}
