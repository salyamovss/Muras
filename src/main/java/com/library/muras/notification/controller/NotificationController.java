package com.library.muras.notification.controller;

import com.library.muras.notification.dto.response.NotificationResponse;
import com.library.muras.notification.service.InboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final InboxService inboxService;

    @GetMapping
    public Page<NotificationResponse> getMine(@RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "10") int size) {
        return inboxService.getMine(page, size);
    }

    @GetMapping("/unread-count")
    public Map<String, Long> countUnread() {
        return Map.of("count", inboxService.countUnread());
    }

    @PostMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markRead(@PathVariable UUID id) {
        inboxService.markRead(id);
    }

    @PostMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAllRead() {
        inboxService.markAllRead();
    }
}
