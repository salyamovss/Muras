package com.library.muras.notification.listener;

import com.library.muras.catalog.event.TopicRequestEvent;
import com.library.muras.notification.service.InboxService;
import com.library.muras.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class TopicRequestListener {

    private final NotificationService notificationService;
    private final InboxService inboxService;

    @Async
    @TransactionalEventListener
    public void onTopicRequest(TopicRequestEvent event) {
        try {
            inboxService.recordTopicRequest(event.requestId());
        } catch (RuntimeException e) {
            log.error("Could not save notifications for topic request {}", event.requestId(), e);
        }
        try {
            notificationService.notifyTopicRequest(event.requestId());
        } catch (RuntimeException e) {
            log.error("Could not send notification for topic request {}", event.requestId(), e);
        }
    }
}
