package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.requests.ReviewRequestFilter;
import com.library.muras.catalog.dto.response.ReviewRequestListItem;
import com.library.muras.catalog.dto.response.ReviewRequestResponse;
import com.library.muras.catalog.service.ReviewRequestQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/catalog")
@RequiredArgsConstructor
public class ReviewRequestController {

    private final ReviewRequestQueryService queryService;

    // «Мои запросы» (админ)
    @GetMapping("/review-requests/my")
    public ResponseEntity<Page<ReviewRequestListItem>> getMyRequests(@ModelAttribute ReviewRequestFilter filter,
                                                                     @RequestParam(defaultValue = "0") int page,
                                                                     @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(queryService.getMyRequests(filter, page, size));
    }

    // «Запросы на публикацию» (суперадмин); ожидающие решения: ?decision=PENDING
    @GetMapping("/review-requests")
    public ResponseEntity<Page<ReviewRequestListItem>> getAllRequests(@ModelAttribute ReviewRequestFilter filter,
                                                                      @RequestParam(defaultValue = "0") int page,
                                                                      @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(queryService.getAllRequests(filter, page, size));
    }

    @GetMapping("/materials/{materialId}/reviews")
    public ResponseEntity<List<ReviewRequestResponse>> getMaterialHistory(@PathVariable UUID materialId) {
        return ResponseEntity.ok(queryService.getMaterialHistory(materialId));
    }
}
