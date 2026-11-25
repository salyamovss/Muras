package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.response.FileContent;
import com.library.muras.catalog.dto.response.MaterialFileResponse;
import com.library.muras.catalog.enums.FileRole;
import com.library.muras.catalog.service.MaterialFileService;
import com.library.muras.common.config.SecurityConfig;
import com.library.muras.common.config.jwt.JwtService;
import com.library.muras.common.security.CustomUserDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRange;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({MaterialFileController.class, PublicMaterialFileController.class})
@Import(SecurityConfig.class)
class MaterialFileControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean MaterialFileService fileService;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;

    private final UUID materialId = UUID.randomUUID();
    private final UUID fileId = UUID.randomUUID();
    private final MockMultipartFile pdf =
            new MockMultipartFile("file", "book.pdf", "application/pdf", "%PDF-1.7\n".getBytes());

    @Test
    void anonymousCannotUpload() throws Exception {
        mvc.perform(multipart("/api/v1/catalog/materials/{id}/files", materialId).file(pdf))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(fileService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void uploadNeedsEditPermission() throws Exception {
        mvc.perform(multipart("/api/v1/catalog/materials/{id}/files", materialId).file(pdf))
                .andExpect(status().isForbidden());
        verifyNoInteractions(fileService);
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "MATERIAL_EDIT"})
    void adminUploadsPrimaryByDefault() throws Exception {
        when(fileService.upload(eq(materialId), any(), eq(FileRole.PRIMARY))).thenReturn(
                new MaterialFileResponse(fileId, FileRole.PRIMARY, "book.pdf", "application/pdf", 9L, Instant.now()));

        mvc.perform(multipart("/api/v1/catalog/materials/{id}/files", materialId).file(pdf))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.contentType").value("application/pdf"));
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "MATERIAL_EDIT"})
    void coverRoleIsPassedThrough() throws Exception {
        mvc.perform(multipart("/api/v1/catalog/materials/{id}/files", materialId).file(pdf).param("role", "COVER"))
                .andExpect(status().isCreated());
        verify(fileService).upload(eq(materialId), any(), eq(FileRole.COVER));
    }

    @Test
    void publicFileIsServedInline() throws Exception {
        when(fileService.downloadPublished(eq("manas"), eq(fileId), isNull(), eq(false)))
                .thenReturn(content(0, 8, 9, false));

        mvc.perform(get("/api/v1/public/materials/manas/files/{fileId}", fileId))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "application/pdf"))
                .andExpect(header().string(HttpHeaders.CONTENT_LENGTH, "9"))
                .andExpect(header().string(HttpHeaders.ACCEPT_RANGES, "bytes"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, org.hamcrest.Matchers.startsWith("inline")));
    }

    @Test
    void rangeRequestGetsPartialContent() throws Exception {
        when(fileService.downloadPublished(eq("manas"), eq(fileId), any(HttpRange.class), eq(false)))
                .thenReturn(content(2, 5, 9, true));

        mvc.perform(get("/api/v1/public/materials/manas/files/{fileId}", fileId).header(HttpHeaders.RANGE, "bytes=2-5"))
                .andExpect(status().isPartialContent())
                .andExpect(header().string(HttpHeaders.CONTENT_RANGE, "bytes 2-5/9"))
                .andExpect(header().string(HttpHeaders.CONTENT_LENGTH, "4"));
    }

    @Test
    void readOnlyMaterialCannotBeDownloaded() throws Exception {
        when(fileService.downloadPublished(eq("manas"), eq(fileId), isNull(), eq(true)))
                .thenThrow(new AccessDeniedException("Material is read only"));

        mvc.perform(get("/api/v1/public/materials/manas/files/{fileId}", fileId).param("download", "true"))
                .andExpect(status().isForbidden());
    }

    private FileContent content(long start, long end, long total, boolean partial) {
        byte[] body = new byte[(int) (end - start + 1)];
        return new FileContent(new ByteArrayInputStream(body), "application/pdf", "book.pdf",
                start, end, total, partial);
    }
}
