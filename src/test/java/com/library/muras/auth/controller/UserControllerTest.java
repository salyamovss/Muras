package com.library.muras.auth.controller;

import com.library.muras.auth.service.UserService;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UserController.class)
@Import(SecurityConfig.class)
class UserControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean UserService userService;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;

    @Test
    @WithMockUser(authorities = {"ROLE_SUPERADMIN", "USER_MANAGE"})
    void userManagerSeesUsers() throws Exception {
        when(userService.getAll()).thenReturn(List.of());

        mvc.perform(get("/users")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "USER_MANAGE"})
    void adminWithPermissionCanManageUsers() throws Exception {
        UUID id = UUID.randomUUID();

        mvc.perform(put("/users/{id}/access", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"ADMIN\",\"permissions\":[\"MATERIAL_EDIT\"]}"))
                .andExpect(status().isOk());
        verify(userService).updateAccess(eq(id), any());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_SUPERADMIN", "MATERIAL_EDIT"})
    void superadminWithoutPermissionIsForbidden() throws Exception {
        mvc.perform(get("/users")).andExpect(status().isForbidden());
        verifyNoInteractions(userService);
    }

    @Test
    @WithMockUser(authorities = {"ROLE_SUPERADMIN", "USER_MANAGE"})
    void unknownPermissionIsRejected() throws Exception {
        mvc.perform(put("/users/{id}/access", UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"ADMIN\",\"permissions\":[\"EVERYTHING\"]}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(userService);
    }
}
