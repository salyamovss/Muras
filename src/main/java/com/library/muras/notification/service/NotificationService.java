package com.library.muras.notification.service;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.catalog.event.MaterialReviewEvent;

import java.util.UUID;

public interface NotificationService {
    void notifyMaterialReview(MaterialReviewEvent event);

    void notifyTopicRequest(UUID requestId);

    void notifyOriginalLanguageRequested(User admin, String languageName, String code, String comment);
}
