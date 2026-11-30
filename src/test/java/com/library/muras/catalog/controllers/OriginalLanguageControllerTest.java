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
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OriginalLanguageController.class)
@Import(SecurityConfig.class)
class OriginalLanguageControllerTest {

    private static final String BODY = """
            {"code":"kk","names":{"ky":"Казак тили","ru":"Казахский","en":"Kazakh"}}
            """;

    @Autowired MockMvc mvc;
    @MockitoBean OriginalLanguageService originalLanguageService;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;

    private static OriginalLanguageResponse kazakh() {
        return new OriginalLanguageResponse("kk", Map.of("en", "Kazakh"), false, true, 0);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminReadsList() throws Exception {
        when(originalLanguageService.search(null)).thenReturn(List.of(
                new OriginalLanguageResponse("fa", Map.of("en", "Persian"), false, true, 3)));

        mvc.perform(get("/api/v1/original-languages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("fa"))
                .andExpect(jsonPath("$[0].main").value(false))
                .andExpect(jsonPath("$[0].materialsCount").value(3));
    }

    @Test
    @WithMockUser(authorities = {"ROLE_SUPERADMIN", "DICTIONARY_MANAGE"})
    void superadminAddsLanguage() throws Exception {
        when(originalLanguageService.create(any())).thenReturn(kazakh());

        mvc.perform(post("/api/v1/original-languages").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_SUPERADMIN", "DICTIONARY_MANAGE"})
    void invalidCodeIsRejected() throws Exception {
        mvc.perform(post("/api/v1/original-languages").contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.replace("\"kk\"", "\"Kazakh\"")))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(originalLanguageService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCannotChangeList() throws Exception {
        mvc.perform(post("/api/v1/original-languages").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/v1/original-languages/kk").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/v1/original-languages/kk/visibility").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"visible\":false}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/original-languages/kk")).andExpect(status().isForbidden());
        verifyNoInteractions(originalLanguageService);
    }

    @Test
    @WithMockUser(authorities = {"ROLE_SUPERADMIN", "DICTIONARY_MANAGE"})
    void superadminHidesAndDeletesLanguage() throws Exception {
        when(originalLanguageService.setVisible("kk", false)).thenReturn(kazakh());

        mvc.perform(patch("/api/v1/original-languages/kk/visibility").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"visible\":false}"))
                .andExpect(status().isOk());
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
