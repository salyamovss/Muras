package com.library.muras.notification.service;

import com.library.muras.catalog.event.MaterialReviewEvent;
import com.library.muras.notification.dto.response.NotificationResponse;
import org.springframework.data.domain.Page;

import java.util.UUID;

// уведомления в панели управления
public interface InboxService {

    void recordMaterialReview(MaterialReviewEvent event);

    void recordTopicRequest(UUID requestId);

    Page<NotificationResponse> getMine(int page, int size);

    long countUnread();

    void markRead(UUID id);

    void markAllRead();
}
