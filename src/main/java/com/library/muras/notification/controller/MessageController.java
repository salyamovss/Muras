package com.library.muras.notification.controller;

import com.library.muras.notification.dto.request.MessageRequest;
import com.library.muras.notification.dto.response.MessageResponse;
import com.library.muras.notification.dto.response.RecipientResponse;
import com.library.muras.notification.service.MessageAttachments;
import com.library.muras.notification.service.MessageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/messages")
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;
    private final MessageAttachments messageAttachments;

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public MessageResponse send(@Valid @RequestBody MessageRequest request) {
        return messageService.send(request);
    }

    // письмо с файлами: часть message в JSON, файлы в частях files
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public MessageResponse sendWithFiles(@Valid @RequestPart("message") MessageRequest request,
                                         @RequestPart(value = "files", required = false) List<MultipartFile> files) {
        return messageService.send(request, messageAttachments.read(files));
    }

    @GetMapping("/recipients")
    public List<RecipientResponse> getRecipients() {
        return messageService.getRecipients();
    }
}
