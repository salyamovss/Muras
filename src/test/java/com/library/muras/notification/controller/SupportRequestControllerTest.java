package com.library.muras.notification.controller;

import com.library.muras.common.config.SecurityConfig;
import com.library.muras.common.config.jwt.JwtService;
import com.library.muras.common.security.CustomUserDetailsService;
import com.library.muras.notification.service.MessageAttachments;
import com.library.muras.notification.service.SupportRequestService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SupportRequestController.class)
@Import(SecurityConfig.class)
class SupportRequestControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean SupportRequestService service;
    @MockitoBean MessageAttachments attachments;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCannotReadRequests() throws Exception {
        mvc.perform(get("/api/v1/support-requests")).andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    @WithMockUser(roles = "SUPERADMIN")
    void superadminRepliesWithFiles() throws Exception {
        UUID id = UUID.randomUUID();
        when(attachments.read(any())).thenReturn(List.of());

        mvc.perform(multipart("/api/v1/support-requests/{id}/replies", id)
                        .file(new MockMultipartFile("reply", "", MediaType.APPLICATION_JSON_VALUE,
                                "{\"subject\":\"Ответ\",\"text\":\"Спасибо\"}".getBytes()))
                        .file(new MockMultipartFile("files", "a.pdf", "application/pdf", new byte[]{1})))
                .andExpect(status().isOk());
        verify(service).reply(eq(id), any(), any());
    }

    @Test
    @WithMockUser(roles = "SUPERADMIN")
    void emptyReplyIsRejected() throws Exception {
        mvc.perform(multipart("/api/v1/support-requests/{id}/replies", UUID.randomUUID())
                        .file(new MockMultipartFile("reply", "", MediaType.APPLICATION_JSON_VALUE,
                                "{\"subject\":\"\",\"text\":\"\"}".getBytes())))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
}
