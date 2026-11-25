package com.library.muras.catalog.controllers;

import com.library.muras.catalog.service.MaterialBulkService;
import com.library.muras.catalog.service.MaterialService;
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
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// права на действия с материалами проверяются в SecurityConfig
@WebMvcTest(MaterialController.class)
@Import(SecurityConfig.class)
class MaterialControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean MaterialService materialService;
    @MockitoBean MaterialBulkService materialBulkService;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;

    private final UUID id = UUID.randomUUID();

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "MATERIAL_SUBMIT"})
    void adminWithSubmitPermissionSubmits() throws Exception {
        mvc.perform(post("/api/v1/catalog/materials/{id}/submit", id)).andExpect(status().isOk());
        verify(materialService).submitForReview(id);
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "MATERIAL_EDIT"})
    void adminWithoutSubmitPermissionCannotSubmit() throws Exception {
        mvc.perform(post("/api/v1/catalog/materials/{id}/submit", id)).andExpect(status().isForbidden());
        verifyNoInteractions(materialService);
    }

    @Test
    @WithMockUser(authorities = {"ROLE_SUPERADMIN", "MATERIAL_SUBMIT"})
    void superadminDoesNotSubmit() throws Exception {
        mvc.perform(post("/api/v1/catalog/materials/{id}/submit", id)).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "MATERIAL_SUBMIT"})
    void deleteNeedsEditPermission() throws Exception {
        mvc.perform(delete("/api/v1/catalog/materials/{id}", id)).andExpect(status().isForbidden());
        verifyNoInteractions(materialService);
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "MATERIAL_EDIT"})
    void reviewHistoryNeedsPermission() throws Exception {
        mvc.perform(get("/api/v1/catalog/materials/{id}/review", id)).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "MATERIAL_EDIT", "MATERIAL_SUBMIT"})
    void adminCannotApprove() throws Exception {
        mvc.perform(post("/api/v1/catalog/materials/{id}/approve", id)).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "SUPERADMIN")
    void superadminApprovesWithoutExtraPermissions() throws Exception {
        mvc.perform(post("/api/v1/catalog/materials/{id}/approve", id)).andExpect(status().isOk());
        verify(materialService).approveAndPublish(id);
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "MATERIAL_SUBMIT"})
    void bulkSubmitWithSubmitPermission() throws Exception {
        mvc.perform(post("/api/v1/catalog/materials/bulk-submit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"materialIds\":[\"" + id + "\"]}"))
                .andExpect(status().isOk());
        verify(materialBulkService).submitForReview(List.of(id));
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "MATERIAL_EDIT"})
    void bulkSubmitNeedsSubmitPermission() throws Exception {
        mvc.perform(post("/api/v1/catalog/materials/bulk-submit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"materialIds\":[\"" + id + "\"]}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(materialBulkService);
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "MATERIAL_SUBMIT"})
    void bulkSubmitNeedsIds() throws Exception {
        mvc.perform(post("/api/v1/catalog/materials/bulk-submit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"materialIds\":[]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "SUPERADMIN")
    void superadminReturnsWithoutBody() throws Exception {
        mvc.perform(post("/api/v1/catalog/materials/{id}/reject", id)).andExpect(status().isOk());
        verify(materialService).rejectPublication(id, null);
    }
}
