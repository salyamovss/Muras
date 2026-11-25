package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.requests.ReviewRemarkRequest;
import com.library.muras.catalog.dto.response.ReviewRemarkResponse;

import java.util.List;
import java.util.UUID;

public interface ReviewRemarkService {

    // замечания последней проверки; после публикации список пустой
    List<ReviewRemarkResponse> getCurrentRemarks(UUID materialId);

    ReviewRemarkResponse addRemark(UUID materialId, ReviewRemarkRequest request);

    void deleteRemark(UUID materialId, UUID remarkId);
}
