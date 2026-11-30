package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.requests.BulkSubmitRequest;
import com.library.muras.catalog.dto.requests.MaterialSaveRequest;
import com.library.muras.catalog.dto.requests.RejectPublicationRequest;
import com.library.muras.catalog.dto.requests.ReviewReasonRequest;
import com.library.muras.catalog.dto.requests.UnpublishRequest;
import com.library.muras.catalog.dto.response.BulkSubmitResponse;
import com.library.muras.catalog.dto.response.MaterialResponse;
import com.library.muras.catalog.dto.response.ReviewRequestResponse;
import com.library.muras.catalog.service.MaterialBulkService;
import com.library.muras.catalog.service.MaterialService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/catalog/materials")
@RequiredArgsConstructor
public class MaterialController {

    private final MaterialService materialService;
    private final MaterialBulkService materialBulkService;

    @PostMapping
    public ResponseEntity<MaterialResponse> createMaterial(@Valid @RequestBody MaterialSaveRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(materialService.createMaterial(request));
    }

    @GetMapping("/{materialId}")
    public ResponseEntity<MaterialResponse> getMaterialById(@PathVariable UUID materialId) {
        return ResponseEntity.ok(materialService.getMaterialById(materialId));
    }

    @PutMapping("/{materialId}")
    public ResponseEntity<MaterialResponse> updateMaterial(@PathVariable UUID materialId,
                                                           @Valid @RequestBody MaterialSaveRequest request) {
        return ResponseEntity.ok(materialService.updateMaterial(materialId, request));
    }

    @DeleteMapping("/{materialId}")
    public ResponseEntity<Void> deleteMaterial(@PathVariable UUID materialId) {
        materialService.deleteMaterial(materialId);
        return ResponseEntity.noContent().build();
    }

    // ---------- проверка и публикация ----------

    @PostMapping("/{materialId}/submit")
    public ResponseEntity<MaterialResponse> submitForReview(@PathVariable UUID materialId) {
        return ResponseEntity.ok(materialService.submitForReview(materialId));
    }

    // отправка нескольких черновиков сразу; неподходящие возвращаются в failed с причиной
    @PostMapping("/bulk-submit")
    public ResponseEntity<BulkSubmitResponse> submitForReview(@Valid @RequestBody BulkSubmitRequest request) {
        return ResponseEntity.ok(materialBulkService.submitForReview(request.materialIds()));
    }

    @PostMapping("/{materialId}/approve")
    public ResponseEntity<MaterialResponse> approveAndPublish(@PathVariable UUID materialId) {
        return ResponseEntity.ok(materialService.approveAndPublish(materialId));
    }

    @PostMapping("/{materialId}/reject")
    public ResponseEntity<MaterialResponse> rejectPublication(
            @PathVariable UUID materialId,
            @Valid @RequestBody(required = false) RejectPublicationRequest request) {
        return ResponseEntity.ok(materialService.rejectPublication(materialId, request));
    }

    // ---------- снятие опубликованного материала ----------

    @PostMapping("/{materialId}/deletion-request")
    public ResponseEntity<MaterialResponse> requestDeletion(@PathVariable UUID materialId,
                                                            @Valid @RequestBody ReviewReasonRequest request) {
        return ResponseEntity.ok(materialService.requestDeletion(materialId, request));
    }

    @PostMapping("/{materialId}/deletion-request/approve")
    public ResponseEntity<MaterialResponse> approveDeletion(@PathVariable UUID materialId) {
        return ResponseEntity.ok(materialService.approveDeletion(materialId));
    }

    @PostMapping("/{materialId}/deletion-request/reject")
    public ResponseEntity<MaterialResponse> rejectDeletion(@PathVariable UUID materialId,
                                                           @Valid @RequestBody ReviewReasonRequest request) {
        return ResponseEntity.ok(materialService.rejectDeletion(materialId, request));
    }

    // ---------- архив ----------

    @PostMapping("/{materialId}/unpublish")
    public ResponseEntity<MaterialResponse> unpublish(@PathVariable UUID materialId,
                                                      @Valid @RequestBody(required = false) UnpublishRequest request) {
        return ResponseEntity.ok(materialService.unpublish(materialId, request));
    }

    @PostMapping("/{materialId}/restore")
    public ResponseEntity<MaterialResponse> restore(@PathVariable UUID materialId) {
        return ResponseEntity.ok(materialService.restoreFromArchive(materialId));
    }

    @PostMapping("/{materialId}/return-to-author")
    public ResponseEntity<MaterialResponse> returnToAuthor(@PathVariable UUID materialId) {
        return ResponseEntity.ok(materialService.returnToAuthor(materialId));
    }

    // последний запрос на проверку: отсюда админ видит причину отказа
    @GetMapping("/{materialId}/review")
    public ResponseEntity<ReviewRequestResponse> getLastReviewRequest(@PathVariable UUID materialId) {
        return ResponseEntity.ok(materialService.getLastReviewRequest(materialId));
    }
}