package com.library.muras.notification.controller;

import com.library.muras.common.config.SecurityConfig;
import com.library.muras.common.config.jwt.JwtService;
import com.library.muras.common.security.CustomUserDetailsService;
import com.library.muras.notification.dto.response.MessageResponse;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.ErrorCode;
import com.library.muras.notification.service.MessageAttachments;
import com.library.muras.notification.service.MessageService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MessageController.class)
@Import(SecurityConfig.class)
class MessageControllerTest {

    private static final String BODY = """
            {"subject":"Вопрос","text":"Как оформить источник?"}
            """;

    @Autowired MockMvc mvc;
    @MockitoBean MessageService messageService;
    @MockitoBean MessageAttachments messageAttachments;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminSendsMessage() throws Exception {
        when(messageService.send(any())).thenReturn(new MessageResponse(List.of(), List.of()));

        mvc.perform(post("/api/v1/messages").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void emptyTextIsRejected() throws Exception {
        mvc.perform(post("/api/v1/messages").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subject\":\"Вопрос\",\"text\":\" \"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(messageService);
    }

    @Test
    @WithMockUser(roles = "SUPERADMIN")
    void smtpFailureIsReported() throws Exception {
        when(messageService.send(any())).thenThrow(new MailSendException("connection refused"));

        mvc.perform(post("/api/v1/messages").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void recipientsWithoutEmailGetErrorCode() throws Exception {
        when(messageService.send(any())).thenThrow(
                new BadRequestException(ErrorCode.RECIPIENTS_WITHOUT_EMAIL, "None of the recipients has an email"));

        mvc.perform(post("/api/v1/messages").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("RECIPIENTS_WITHOUT_EMAIL"))
                .andExpect(jsonPath("$.message").value("None of the recipients has an email"));
    }

    @Test
    void anonymousCannotSend() throws Exception {
        mvc.perform(post("/api/v1/messages").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        verifyNoInteractions(messageService);
    }

    @Test
    @WithMockUser(roles = "SUPERADMIN")
    void sendsMessageWithFiles() throws Exception {
        when(messageAttachments.read(any())).thenReturn(List.of());
        when(messageService.send(any(), any())).thenReturn(new MessageResponse(List.of(), List.of()));

        mvc.perform(multipart("/api/v1/messages")
                        .file(new MockMultipartFile("message", "", MediaType.APPLICATION_JSON_VALUE, BODY.getBytes()))
                        .file(new MockMultipartFile("files", "akt.pdf", "application/pdf", new byte[]{1})))
                .andExpect(status().isOk());
        verify(messageAttachments).read(argThat(files -> files.size() == 1));
    }

    @Test
    @WithMockUser(roles = "SUPERADMIN")
    void badAttachmentIsRejected() throws Exception {
        when(messageAttachments.read(any())).thenThrow(new BadRequestException("This file type cannot be attached"));

        mvc.perform(multipart("/api/v1/messages")
                        .file(new MockMultipartFile("message", "", MediaType.APPLICATION_JSON_VALUE, BODY.getBytes()))
                        .file(new MockMultipartFile("files", "run.exe", "application/octet-stream", new byte[]{1})))
                .andExpect(status().isBadRequest());
        verify(messageService, never()).send(any(), any());
    }
}
