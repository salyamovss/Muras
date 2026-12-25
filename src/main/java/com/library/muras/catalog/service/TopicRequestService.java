package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.requests.CategorySaveRequest;
import com.library.muras.catalog.dto.requests.TopicRequestCreateRequest;
import com.library.muras.catalog.dto.response.CategoryResponse;
import com.library.muras.catalog.dto.response.TopicRequestResponse;

import java.util.List;
import java.util.UUID;

public interface TopicRequestService {

    TopicRequestResponse create(TopicRequestCreateRequest request);

    List<TopicRequestResponse> getNew();

    CategoryResponse approve(UUID id, CategorySaveRequest request);

    void decline(UUID id, String reason);
}
