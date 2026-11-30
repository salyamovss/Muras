package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.response.PurgeResponse;
import com.library.muras.catalog.dto.response.StorageUsageResponse;
import com.library.muras.catalog.service.MaterialPurgeService;
import com.library.muras.catalog.service.StorageUsageService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/storage")
@RequiredArgsConstructor
public class StorageController {

    private final StorageUsageService storageUsageService;
    private final MaterialPurgeService purgeService;

    @GetMapping
    public StorageUsageResponse getUsage() {
        return storageUsageService.getUsage();
    }

    // материал удаляется навсегда вместе с файлами, вернуть его нельзя
    @DeleteMapping("/materials/{materialId}")
    public PurgeResponse purgeMaterial(@PathVariable UUID materialId) {
        return purgeService.purge(materialId);
    }

    @PostMapping("/purge-deleted")
    public PurgeResponse purgeDeleted() {
        return purgeService.purgeDeleted();
    }
}
