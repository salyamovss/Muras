package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.response.StorageUsageResponse;
import com.library.muras.catalog.dto.response.PurgeResponse;
import com.library.muras.catalog.service.MaterialPurgeService;
import com.library.muras.catalog.service.StorageUsageService;
import com.library.muras.common.config.SecurityConfig;
import com.library.muras.common.config.jwt.JwtService;
import com.library.muras.common.security.CustomUserDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StorageController.class)
@Import(SecurityConfig.class)
class StorageControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean StorageUsageService storageUsageService;
    @MockitoBean MaterialPurgeService purgeService;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;

    @Test
    @WithMockUser(authorities = {"ROLE_SUPERADMIN", "STORAGE_VIEW"})
    void superadminSeesUsage() throws Exception {
        when(storageUsageService.getUsage()).thenReturn(new StorageUsageResponse(
                new StorageUsageResponse.Disk(100, 95, 5, true), 40, 2, 0, 10L,
                List.of(new StorageUsageResponse.TypeUsage("VIDEO", 40, 2)), List.of()));

        mvc.perform(get("/api/v1/storage"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.disk.freeBytes").value(5))
                .andExpect(jsonPath("$.disk.lowSpace").value(true))
                .andExpect(jsonPath("$.byType[0].type").value("VIDEO"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCannotSeeUsage() throws Exception {
        mvc.perform(get("/api/v1/storage")).andExpect(status().isForbidden());
        verifyNoInteractions(storageUsageService);
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "STORAGE_VIEW"})
    void adminWithStorageAccessSeesUsage() throws Exception {
        mvc.perform(get("/api/v1/storage")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_SUPERADMIN", "STORAGE_VIEW"})
    void superadminPurgesMaterial() throws Exception {
        UUID id = UUID.randomUUID();
        when(purgeService.purge(id)).thenReturn(new PurgeResponse(1, 2, 300));

        mvc.perform(delete("/api/v1/storage/materials/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.freedBytes").value(300));
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "STORAGE_VIEW"})
    void adminWithStorageAccessCannotPurge() throws Exception {
        mvc.perform(post("/api/v1/storage/purge-deleted")).andExpect(status().isForbidden());
        verifyNoInteractions(purgeService);
    }
}
