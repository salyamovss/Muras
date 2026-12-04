package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.requests.CategorySaveRequest;
import com.library.muras.catalog.dto.response.CategoryResponse;
import com.library.muras.catalog.service.CategoryCoverService;
import com.library.muras.catalog.service.CategoryService;
import com.library.muras.common.config.SecurityConfig;
import com.library.muras.common.config.jwt.JwtService;
import com.library.muras.common.security.CustomUserDetailsService;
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
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CategoryController.class)
@Import(SecurityConfig.class)
class CategoryControllerTest {

    private static final String BODY = """
            {"slug":"traditional-knowledge",
             "names":{"ky":"Салттуу билим","ru":"Традиционные знания","en":"Traditional knowledge"}}
            """;

    @Autowired MockMvc mvc;
    @MockitoBean CategoryService categoryService;
    @MockitoBean CategoryCoverService categoryCoverService;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;

    private static CategoryResponse response(UUID id) {
        return new CategoryResponse(id, "traditional-knowledge", Map.of("en", "Traditional knowledge"), Map.of(), null, true, 4);
    }

    @Test
    @WithMockUser(authorities = {"ROLE_SUPERADMIN", "DICTIONARY_MANAGE"})
    void superadminCreatesCategory() throws Exception {
        when(categoryService.create(any(CategorySaveRequest.class))).thenReturn(response(UUID.randomUUID()));

        mvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.materialsCount").value(4));
    }

    @Test
    @WithMockUser(authorities = {"ROLE_SUPERADMIN", "DICTIONARY_MANAGE"})
    void namesInAllMainLanguagesAreRequired() throws Exception {
        mvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slug\":\"history\",\"names\":{\"ru\":\"История\"}}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.names").exists());
        verifyNoInteractions(categoryService);
    }

    @Test
    @WithMockUser(authorities = {"ROLE_SUPERADMIN", "DICTIONARY_MANAGE"})
    void slugMustBeLatin() throws Exception {
        mvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.replace("traditional-knowledge", "Традиции")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.slug").exists());
        verifyNoInteractions(categoryService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanReadButNotChange() throws Exception {
        when(categoryService.search(null)).thenReturn(List.of());
        UUID id = UUID.randomUUID();

        mvc.perform(get("/api/v1/categories")).andExpect(status().isOk());
        mvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/v1/categories/" + id).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/v1/categories/" + id + "/visibility").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"visible\":false}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/categories/" + id)).andExpect(status().isForbidden());

        verify(categoryService).search(null);
        verifyNoMoreInteractions(categoryService);
    }

    @Test
    void anonymousCannotReadAdminList() throws Exception {
        mvc.perform(get("/api/v1/categories")).andExpect(status().isUnauthorized());
        verifyNoInteractions(categoryService);
    }

    @Test
    @WithMockUser(authorities = {"ROLE_SUPERADMIN", "DICTIONARY_MANAGE"})
    void searchIsPassedToService() throws Exception {
        when(categoryService.search("трад")).thenReturn(List.of(response(UUID.randomUUID())));

        mvc.perform(get("/api/v1/categories").param("search", "трад"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].slug").value("traditional-knowledge"));
    }

    @Test
    @WithMockUser(authorities = {"ROLE_SUPERADMIN", "DICTIONARY_MANAGE"})
    void superadminTogglesVisibility() throws Exception {
        UUID id = UUID.randomUUID();
        when(categoryService.setVisible(id, false)).thenReturn(response(id));

        mvc.perform(patch("/api/v1/categories/" + id + "/visibility").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"visible\":false}"))
                .andExpect(status().isOk());
        verify(categoryService).setVisible(id, false);
    }

    @Test
    @WithMockUser(authorities = {"ROLE_SUPERADMIN", "DICTIONARY_MANAGE"})
    void visibilityValueIsRequired() throws Exception {
        mvc.perform(patch("/api/v1/categories/" + UUID.randomUUID() + "/visibility")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(categoryService);
    }

    @Test
    @WithMockUser(authorities = {"ROLE_SUPERADMIN", "DICTIONARY_MANAGE"})
    void superadminUpdatesAndDeletes() throws Exception {
        UUID id = UUID.randomUUID();
        when(categoryService.update(eq(id), any())).thenReturn(response(id));

        mvc.perform(put("/api/v1/categories/" + id).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/v1/categories/" + id)).andExpect(status().isNoContent());
        verify(categoryService).delete(id, false);
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "DICTIONARY_MANAGE"})
    void onlySuperadminDeletesWithMaterials() throws Exception {
        mvc.perform(delete("/api/v1/categories/{id}", UUID.randomUUID()).param("withMaterials", "true"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(categoryService);
    }

    @Test
    @WithMockUser(authorities = {"ROLE_SUPERADMIN", "DICTIONARY_MANAGE"})
    void superadminDeletesWithMaterials() throws Exception {
        UUID id = UUID.randomUUID();
        mvc.perform(delete("/api/v1/categories/{id}", id).param("withMaterials", "true"))
                .andExpect(status().isNoContent());
        verify(categoryService).delete(id, true);
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "DICTIONARY_MANAGE"})
    void adminWithDictionaryAccessCreatesCategory() throws Exception {
        when(categoryService.create(any(CategorySaveRequest.class))).thenReturn(response(UUID.randomUUID()));

        mvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(roles = "SUPERADMIN")
    void superadminWithoutDictionaryAccessCannotCreate() throws Exception {
        mvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
        verifyNoInteractions(categoryService);
    }

    @Test
    @WithMockUser(authorities = {"ROLE_SUPERADMIN", "DICTIONARY_MANAGE"})
    void superadminUploadsCover() throws Exception {
        UUID id = UUID.randomUUID();
        when(categoryCoverService.upload(eq(id), any())).thenReturn(response(id));
        MockMultipartFile file = new MockMultipartFile("file", "cover.png", "image/png", new byte[]{1, 2, 3});

        mvc.perform(multipart("/api/v1/categories/{id}/cover", id).file(file).with(r -> {
                    r.setMethod("PUT");
                    return r;
                }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCannotChangeCover() throws Exception {
        mvc.perform(delete("/api/v1/categories/{id}/cover", UUID.randomUUID()))
                .andExpect(status().isForbidden());
        verifyNoInteractions(categoryCoverService);
    }
}
