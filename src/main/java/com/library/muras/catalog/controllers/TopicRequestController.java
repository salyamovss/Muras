package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.requests.CategorySaveRequest;
import com.library.muras.catalog.dto.requests.ReviewReasonRequest;
import com.library.muras.catalog.dto.requests.TopicRequestCreateRequest;
import com.library.muras.catalog.dto.response.CategoryResponse;
import com.library.muras.catalog.dto.response.TopicRequestResponse;
import com.library.muras.catalog.service.TopicRequestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/topic-requests")
@RequiredArgsConstructor
public class TopicRequestController {

    private final TopicRequestService topicRequestService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TopicRequestResponse create(@Valid @RequestBody TopicRequestCreateRequest request) {
        return topicRequestService.create(request);
    }

    @GetMapping
    public List<TopicRequestResponse> getNew() {
        return topicRequestService.getNew();
    }

    @PostMapping("/{id}/approve")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse approve(@PathVariable UUID id, @Valid @RequestBody CategorySaveRequest request) {
        return topicRequestService.approve(id, request);
    }

    @PostMapping("/{id}/decline")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void decline(@PathVariable UUID id, @Valid @RequestBody ReviewReasonRequest request) {
        topicRequestService.decline(id, request.reason());
    }
}
