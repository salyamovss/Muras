package com.library.muras.notification.controller;

import com.library.muras.notification.dto.request.MessageRequest;
import com.library.muras.notification.dto.response.MessageResponse;
import com.library.muras.notification.dto.response.RecipientResponse;
import com.library.muras.notification.service.MessageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/messages")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;

    @PostMapping
    public MessageResponse send(@Valid @RequestBody MessageRequest request) {
        return messageService.send(request);
    }

    @GetMapping("/recipients")
    public List<RecipientResponse> getRecipients() {
        return messageService.getRecipients();
    }
}
