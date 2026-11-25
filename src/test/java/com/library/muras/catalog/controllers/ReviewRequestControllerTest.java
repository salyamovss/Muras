package com.library.muras.catalog.controllers;

import com.library.muras.catalog.service.ReviewRemarkService;
import com.library.muras.catalog.service.ReviewRequestQueryService;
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

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({ReviewRequestController.class, ReviewRemarkController.class})
@Import(SecurityConfig.class)
class ReviewRequestControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean ReviewRequestQueryService queryService;
    @MockitoBean ReviewRemarkService remarkService;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;

    private final UUID id = UUID.randomUUID();

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "REQUEST_HISTORY_VIEW"})
    void adminSeesOwnRequestsWithFilters() throws Exception {
        mvc.perform(get("/api/v1/catalog/review-requests/my")
                        .param("type", "PUBLISH").param("decision", "REJECTED").param("search", "манас"))
                .andExpect(status().isOk());
        verify(queryService).getMyRequests(argThat(f -> f.getDecision() != null && "манас".equals(f.getSearch())),
                eq(0), eq(10));
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "MATERIAL_EDIT"})
    void ownRequestsNeedHistoryPermission() throws Exception {
        mvc.perform(get("/api/v1/catalog/review-requests/my")).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/catalog/materials/{id}/reviews", id)).andExpect(status().isForbidden());
        verifyNoInteractions(queryService);
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "REQUEST_HISTORY_VIEW"})
    void adminCannotSeeAllRequests() throws Exception {
        mvc.perform(get("/api/v1/catalog/review-requests")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "SUPERADMIN")
    void superadminSeesAllRequests() throws Exception {
        mvc.perform(get("/api/v1/catalog/review-requests").param("decision", "PENDING"))
                .andExpect(status().isOk());
        verify(queryService).getAllRequests(any(), eq(0), eq(10));
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "MATERIAL_EDIT"})
    void ownerReadsRemarksWithoutHistoryPermission() throws Exception {
        mvc.perform(get("/api/v1/catalog/materials/{id}/remarks", id)).andExpect(status().isOk());
        verify(remarkService).getCurrentRemarks(id);
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "MATERIAL_EDIT", "MATERIAL_SUBMIT", "REQUEST_HISTORY_VIEW"})
    void adminCannotWriteRemarks() throws Exception {
        mvc.perform(post("/api/v1/catalog/materials/{id}/remarks", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"versionCode\":\"ru\",\"text\":\"Опечатка\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/catalog/materials/{id}/remarks/{remarkId}", id, UUID.randomUUID()))
                .andExpect(status().isForbidden());
        verifyNoInteractions(remarkService);
    }

    @Test
    @WithMockUser(roles = "SUPERADMIN")
    void superadminAddsRemark() throws Exception {
        mvc.perform(post("/api/v1/catalog/materials/{id}/remarks", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"versionCode\":\"ru\",\"text\":\"Опечатка\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = "SUPERADMIN")
    void unknownVersionIsRejected() throws Exception {
        mvc.perform(post("/api/v1/catalog/materials/{id}/remarks", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"versionCode\":\"de\",\"text\":\"Опечатка\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(remarkService);
    }
}
