package com.library.muras.notification.controller;

import com.library.muras.common.config.SecurityConfig;
import com.library.muras.common.config.jwt.JwtService;
import com.library.muras.common.security.CustomUserDetailsService;
import com.library.muras.notification.dto.response.SupportSettingsResponse;
import com.library.muras.notification.dto.response.SupportPageResponse;
import com.library.muras.notification.service.SupportQrService;
import com.library.muras.notification.service.SupportService;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SupportController.class)
@Import(SecurityConfig.class)
class SupportControllerTest {

    private static final String BODY = """
            {"name":"Асель","email":"asel@mail.kg","message":"Хочу передать фотографии.","language":"ru"}
            """;

    @Autowired MockMvc mvc;
    @MockitoBean SupportService supportService;
    @MockitoBean SupportQrService qrService;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;

    @Test
    void anonymousVisitorCanSend() throws Exception {
        mvc.perform(post("/api/v1/public/support-messages").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isAccepted());
        verify(supportService).send(any());
    }

    @Test
    void invalidEmailIsRejected() throws Exception {
        mvc.perform(post("/api/v1/public/support-messages").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Асель\",\"email\":\"not-an-email\",\"message\":\"Хочу передать фотографии.\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(supportService);
    }

    @Test
    void anonymousCannotReadSettings() throws Exception {
        mvc.perform(get("/api/v1/settings/support")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCannotChangeSettings() throws Exception {
        mvc.perform(put("/api/v1/settings/support").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"x@muras.kg\"}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(supportService);
    }

    @Test
    @WithMockUser(roles = "SUPERADMIN")
    void superadminChangesSettings() throws Exception {
        when(supportService.updateSettings(any()))
                .thenReturn(new SupportSettingsResponse("x@muras.kg", null, List.of("x@muras.kg")));

        mvc.perform(put("/api/v1/settings/support").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"x@muras.kg\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recipients[0]").value("x@muras.kg"));
    }

    @Test
    void anonymousSeesQrCode() throws Exception {
        when(qrService.getQr()).thenReturn(new SupportQrService.QrImage(new byte[]{1, 2}, "image/png"));

        mvc.perform(get("/api/v1/public/support/qr"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCannotUploadQr() throws Exception {
        mvc.perform(multipart("/api/v1/settings/support/qr")
                        .file(new MockMultipartFile("file", "qr.png", "image/png", new byte[]{1}))
                        .with(request -> { request.setMethod("PUT"); return request; }))
                .andExpect(status().isForbidden());
        verifyNoInteractions(qrService);
    }

    @Test
    @WithMockUser(roles = "SUPERADMIN")
    void superadminUploadsQr() throws Exception {
        when(qrService.upload(any())).thenReturn(new SupportPageResponse(1L));

        mvc.perform(multipart("/api/v1/settings/support/qr")
                        .file(new MockMultipartFile("file", "qr.png", "image/png", new byte[]{1}))
                        .with(request -> { request.setMethod("PUT"); return request; }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.qrVersion").value(1));
    }
}
