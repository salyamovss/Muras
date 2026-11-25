package com.library.muras.notification.listener;

import com.library.muras.catalog.event.MaterialReviewEvent;
import com.library.muras.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

// письма уходят после коммита и в отдельном потоке: сбой почты не откатывает решение по материалу
@Slf4j
@Component
@RequiredArgsConstructor
public class MaterialReviewListener {

    private final NotificationService notificationService;

    @Async
    @TransactionalEventListener
    public void onMaterialReview(MaterialReviewEvent event) {
        try {
            notificationService.notifyMaterialReview(event);
        } catch (RuntimeException e) {
            log.error("Could not send notification for material {}", event.materialId(), e);
        }
    }
}
