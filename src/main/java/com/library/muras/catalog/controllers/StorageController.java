package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.response.StorageUsageResponse;
import com.library.muras.catalog.service.StorageUsageService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/storage")
@RequiredArgsConstructor
public class StorageController {

    private final StorageUsageService storageUsageService;

    @GetMapping
    public StorageUsageResponse getUsage() {
        return storageUsageService.getUsage();
    }
}
