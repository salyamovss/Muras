package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.requests.CategoryCreateRequest;
import com.library.muras.catalog.dto.response.CategoryResponse;
import com.library.muras.catalog.service.CategoryService;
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
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CategoryController.class)
@Import(SecurityConfig.class)
class CategoryControllerTest {

    private static final String CREATE_BODY = """
            {"slug":"traditional-knowledge","translations":[{"languageCode":"ru","name":"Традиционные знания"}]}
            """;

    @Autowired MockMvc mvc;
    @MockitoBean CategoryService categoryService;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;

    @Test
    @WithMockUser(roles = "SUPERADMIN")
    void superadminCreatesCategoryOnCollectionUrl() throws Exception {
        when(categoryService.createCategory(any(CategoryCreateRequest.class)))
                .thenReturn(new CategoryResponse(UUID.randomUUID(), "traditional-knowledge", List.of()));

        mvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY))
                .andExpect(status().isCreated());
        verify(categoryService).createCategory(any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCannotCreateCategory() throws Exception {
        mvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY))
                .andExpect(status().isForbidden());
        verifyNoInteractions(categoryService);
    }

    @Test
    void anonymousCannotCreateCategory() throws Exception {
        mvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(categoryService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void oldCreateUrlWithIdNoLongerCreates() throws Exception {
        // раньше создание висело на POST /categories/{id} и обходило проверку роли
        mvc.perform(post("/api/v1/categories/" + UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON).content(CREATE_BODY))
                .andExpect(status().is4xxClientError());
        verifyNoInteractions(categoryService);
    }

    @Test
    void getByIdBindsPathVariable() throws Exception {
        UUID id = UUID.randomUUID();
        when(categoryService.getCategoryById(id)).thenReturn(new CategoryResponse(id, "slug", List.of()));

        mvc.perform(get("/api/v1/categories/" + id)).andExpect(status().isOk());
        verify(categoryService).getCategoryById(id);
    }

    @Test
    @WithMockUser(roles = "SUPERADMIN")
    void deleteBindsPathVariable() throws Exception {
        UUID id = UUID.randomUUID();

        mvc.perform(delete("/api/v1/categories/" + id)).andExpect(status().isNoContent());
        verify(categoryService).deleteCategory(id);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCannotDeleteCategory() throws Exception {
        mvc.perform(delete("/api/v1/categories/" + UUID.randomUUID())).andExpect(status().isForbidden());
        verifyNoInteractions(categoryService);
    }
}
