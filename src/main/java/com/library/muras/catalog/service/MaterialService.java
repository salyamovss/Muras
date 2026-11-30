package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.requests.MaterialSaveRequest;
import com.library.muras.catalog.dto.requests.RejectPublicationRequest;
import com.library.muras.catalog.dto.requests.ReviewReasonRequest;
import com.library.muras.catalog.dto.requests.UnpublishRequest;
import com.library.muras.catalog.dto.response.MaterialResponse;
import com.library.muras.catalog.dto.response.ReviewRequestResponse;

import java.util.UUID;

public interface MaterialService {

    MaterialResponse createMaterial(MaterialSaveRequest request);

    MaterialResponse updateMaterial(UUID materialId, MaterialSaveRequest request);

    MaterialResponse getMaterialById(UUID materialId);

    void deleteMaterial(UUID materialId);

    // DRAFT, REJECTED -> PENDING_REVIEW
    MaterialResponse submitForReview(UUID materialId);

    // PENDING_REVIEW -> PUBLISHED
    MaterialResponse approveAndPublish(UUID materialId);

    // PENDING_REVIEW -> REJECTED
    MaterialResponse rejectPublication(UUID materialId, RejectPublicationRequest request);

    // PUBLISHED -> DELETE_REQUESTED
    MaterialResponse requestDeletion(UUID materialId, ReviewReasonRequest request);

    // DELETE_REQUESTED -> ARCHIVED
    MaterialResponse approveDeletion(UUID materialId);

    // PUBLISHED или DELETE_REQUESTED -> ARCHIVED, суперадмин без запроса автора
    MaterialResponse unpublish(UUID materialId, UnpublishRequest request);

    // ARCHIVED -> PUBLISHED
    MaterialResponse restoreFromArchive(UUID materialId);

    // ARCHIVED -> DRAFT, автор снова может править
    MaterialResponse returnToAuthor(UUID materialId);

    // DELETE_REQUESTED -> PUBLISHED
    MaterialResponse rejectDeletion(UUID materialId, ReviewReasonRequest request);

    // последний запрос на проверку: из него админ берёт причину отказа
    ReviewRequestResponse getLastReviewRequest(UUID materialId);
}