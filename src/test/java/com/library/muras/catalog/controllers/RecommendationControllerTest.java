package com.library.muras.catalog.controllers;

import com.library.muras.catalog.service.RecommendationService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({RecommendationController.class, PublicRecommendationController.class})
@Import(SecurityConfig.class)
class RecommendationControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean RecommendationService recommendationService;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;

    @Test
    void siteReadsWithoutLogin() throws Exception {
        when(recommendationService.getPublicRecommendations(4)).thenReturn(List.of());

        mvc.perform(get("/api/v1/public/recommendations").param("limit", "4")).andExpect(status().isOk());
        verify(recommendationService).getPublicRecommendations(4);
    }

    @Test
    @WithMockUser(authorities = {"ROLE_SUPERADMIN", "RECOMMENDATION_MANAGE"})
    void superadminSavesList() throws Exception {
        mvc.perform(put("/api/v1/recommendations").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"materialIds\":[\"8c6f2a64-3f55-4c39-9a51-0f8f6a2b1d10\"]}"))
                .andExpect(status().isOk());
        verify(recommendationService).replace(any());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_SUPERADMIN", "RECOMMENDATION_MANAGE"})
    void missingListIsRejected() throws Exception {
        mvc.perform(put("/api/v1/recommendations").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCannotChangeRecommendations() throws Exception {
        mvc.perform(put("/api/v1/recommendations").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"materialIds\":[]}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(recommendationService);
    }
}
