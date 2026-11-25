package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.response.OriginalLanguageResponse;
import com.library.muras.catalog.service.OriginalLanguageService;
import com.library.muras.common.config.SecurityConfig;
import com.library.muras.common.config.jwt.JwtService;
import com.library.muras.common.security.CustomUserDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OriginalLanguageController.class)
@Import(SecurityConfig.class)
class OriginalLanguageControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean OriginalLanguageService originalLanguageService;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;

    @Test
    void anyoneCanReadList() throws Exception {
        when(originalLanguageService.getAll()).thenReturn(List.of(new OriginalLanguageResponse("fa", "Persian", false)));

        mvc.perform(get("/api/v1/original-languages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("fa"))
                .andExpect(jsonPath("$[0].main").value(false));
    }

    @Test
    @WithMockUser(roles = "SUPERADMIN")
    void superadminAddsLanguage() throws Exception {
        when(originalLanguageService.create(any())).thenReturn(new OriginalLanguageResponse("kk", "Kazakh", false));

        mvc.perform(post("/api/v1/original-languages").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"kk\",\"name\":\"Kazakh\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = "SUPERADMIN")
    void invalidCodeIsRejected() throws Exception {
        mvc.perform(post("/api/v1/original-languages").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"Kazakh\",\"name\":\"Kazakh\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(originalLanguageService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCannotChangeList() throws Exception {
        mvc.perform(post("/api/v1/original-languages").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"kk\",\"name\":\"Kazakh\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/v1/original-languages/kk").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Kazakh\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/original-languages/kk")).andExpect(status().isForbidden());
        verifyNoInteractions(originalLanguageService);
    }

    @Test
    @WithMockUser(roles = "SUPERADMIN")
    void superadminDeletesLanguage() throws Exception {
        mvc.perform(delete("/api/v1/original-languages/kk")).andExpect(status().isNoContent());
        verify(originalLanguageService).delete("kk");
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminRequestsMissingLanguage() throws Exception {
        mvc.perform(post("/api/v1/original-languages/requests").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Казахский\",\"code\":\"kk\"}"))
                .andExpect(status().isAccepted());
        verify(originalLanguageService).requestLanguage(any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void languageRequestNeedsName() throws Exception {
        mvc.perform(post("/api/v1/original-languages/requests").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"kk\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(originalLanguageService);
    }
}
