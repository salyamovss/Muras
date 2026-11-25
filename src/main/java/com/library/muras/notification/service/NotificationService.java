package com.library.muras.notification.service;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.catalog.event.MaterialReviewEvent;

public interface NotificationService {
    void notifyMaterialReview(MaterialReviewEvent event);

    void notifyOriginalLanguageRequested(User admin, String languageName, String code, String comment);
}
