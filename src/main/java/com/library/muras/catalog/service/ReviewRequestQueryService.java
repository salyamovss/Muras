package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.requests.ReviewRequestFilter;
import com.library.muras.catalog.dto.response.ReviewRequestListItem;
import com.library.muras.catalog.dto.response.ReviewRequestResponse;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.UUID;

public interface ReviewRequestQueryService {

    // «Мои запросы»: запросы текущего админа
    Page<ReviewRequestListItem> getMyRequests(ReviewRequestFilter filter, int page, int size);

    // «Запросы на публикацию»: все запросы, для суперадмина
    Page<ReviewRequestListItem> getAllRequests(ReviewRequestFilter filter, int page, int size);

    // история проверок одного материала, с замечаниями
    List<ReviewRequestResponse> getMaterialHistory(UUID materialId);
}
