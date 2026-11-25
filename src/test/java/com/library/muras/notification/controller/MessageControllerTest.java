package com.library.muras.notification.controller;

import com.library.muras.common.config.SecurityConfig;
import com.library.muras.common.config.jwt.JwtService;
import com.library.muras.common.security.CustomUserDetailsService;
import com.library.muras.notification.dto.response.MessageResponse;
import com.library.muras.notification.service.MessageService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MessageController.class)
@Import(SecurityConfig.class)
class MessageControllerTest {

    private static final String BODY = """
            {"subject":"Вопрос","text":"Как оформить источник?"}
            """;

    @Autowired MockMvc mvc;
    @MockitoBean MessageService messageService;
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
    void anonymousCannotSend() throws Exception {
        mvc.perform(post("/api/v1/messages").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(messageService);
    }
}
