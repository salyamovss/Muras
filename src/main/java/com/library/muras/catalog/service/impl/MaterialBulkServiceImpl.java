package com.library.muras.catalog.service.impl;

import com.library.muras.catalog.dto.response.BulkSubmitResponse;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.ConflictException;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.service.MaterialBulkService;
import com.library.muras.catalog.service.MaterialService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

// без общей транзакции: каждый материал отправляется в своей,
// поэтому ошибка в одном не откатывает остальные
@Service
@RequiredArgsConstructor
public class MaterialBulkServiceImpl implements MaterialBulkService {

    private final MaterialService materialService;

    @Override
    public BulkSubmitResponse submitForReview(List<UUID> materialIds) {
        List<UUID> submitted = new ArrayList<>();
        List<BulkSubmitResponse.Failure> failed = new ArrayList<>();
        for (UUID id : new LinkedHashSet<>(materialIds)) {
            try {
                materialService.submitForReview(id);
                submitted.add(id);
            } catch (NotFoundException | ConflictException | BadRequestException e) {
                failed.add(new BulkSubmitResponse.Failure(id, e.getMessage()));
            }
        }
        return new BulkSubmitResponse(submitted, failed);
    }
}
