package com.library.muras.auth.controller;

import com.library.muras.auth.service.PermissionTemplateService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PermissionTemplateController.class)
@Import(SecurityConfig.class)
class PermissionTemplateControllerTest {

    private static final String BODY = """
            {"name":"Контент-менеджер","permissions":["MATERIAL_EDIT","RECOMMENDATION_MANAGE"]}
            """;

    @Autowired MockMvc mvc;
    @MockitoBean PermissionTemplateService templateService;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;

    @Test
    @WithMockUser(authorities = {"ROLE_SUPERADMIN", "USER_MANAGE"})
    void superadminCreatesTemplate() throws Exception {
        mvc.perform(post("/api/v1/permission-templates").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated());
        verify(templateService).create(any());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_SUPERADMIN", "USER_MANAGE"})
    void unknownPermissionIsRejected() throws Exception {
        mvc.perform(post("/api/v1/permission-templates").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Тест\",\"permissions\":[\"DELETE_EVERYTHING\"]}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(templateService);
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "USER_MANAGE"})
    void adminManagerReadsButCannotChangeTemplates() throws Exception {
        when(templateService.getAll()).thenReturn(List.of());

        mvc.perform(get("/api/v1/permission-templates")).andExpect(status().isOk());
        mvc.perform(post("/api/v1/permission-templates").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
        verify(templateService, never()).create(any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminWithoutUserManagementCannotRead() throws Exception {
        mvc.perform(get("/api/v1/permission-templates")).andExpect(status().isForbidden());
    }
}
