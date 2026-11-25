package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.requests.ReviewRemarkRequest;
import com.library.muras.catalog.dto.response.ReviewRemarkResponse;
import com.library.muras.catalog.service.ReviewRemarkService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

// замечания суперадмина к языковым версиям материала на проверке
@RestController
@RequestMapping("/api/v1/catalog/materials/{materialId}/remarks")
@RequiredArgsConstructor
public class ReviewRemarkController {

    private final ReviewRemarkService remarkService;

    @GetMapping
    public ResponseEntity<List<ReviewRemarkResponse>> getRemarks(@PathVariable UUID materialId) {
        return ResponseEntity.ok(remarkService.getCurrentRemarks(materialId));
    }

    @PostMapping
    public ResponseEntity<ReviewRemarkResponse> addRemark(@PathVariable UUID materialId,
                                                          @Valid @RequestBody ReviewRemarkRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(remarkService.addRemark(materialId, request));
    }

    @DeleteMapping("/{remarkId}")
    public ResponseEntity<Void> deleteRemark(@PathVariable UUID materialId, @PathVariable UUID remarkId) {
        remarkService.deleteRemark(materialId, remarkId);
        return ResponseEntity.noContent().build();
    }
}
