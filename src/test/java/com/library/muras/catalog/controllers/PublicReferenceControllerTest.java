package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.response.PublicCategoryResponse;
import com.library.muras.catalog.dto.response.PublicCountryResponse;
import com.library.muras.catalog.dto.response.PublicReferenceResponse;
import com.library.muras.catalog.service.CategoryCoverService;
import com.library.muras.catalog.service.CategoryService;
import com.library.muras.catalog.service.CountryCoverService;
import com.library.muras.catalog.service.CountryService;
import com.library.muras.catalog.service.CoverImage;
import com.library.muras.catalog.service.MaterialTypeService;
import com.library.muras.catalog.service.OriginalLanguageService;
import com.library.muras.common.config.SecurityConfig;
import com.library.muras.common.config.jwt.JwtService;
import com.library.muras.common.security.CustomUserDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PublicReferenceController.class)
@Import(SecurityConfig.class)
class PublicReferenceControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean CountryService countryService;
    @MockitoBean CountryCoverService countryCoverService;
    @MockitoBean CategoryService categoryService;
    @MockitoBean CategoryCoverService categoryCoverService;
    @MockitoBean OriginalLanguageService originalLanguageService;
    @MockitoBean MaterialTypeService materialTypeService;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;

    @Test
    void anonymousGetsVisibleReferences() throws Exception {
        when(countryService.getVisible()).thenReturn(List.of(
                new PublicCountryResponse(UUID.randomUUID(), "KGZ", Map.of("ky", "Кыргызстан"), true, null)));
        when(categoryService.getVisible()).thenReturn(List.of(
                new PublicCategoryResponse(UUID.randomUUID(), "history", Map.of("ru", "История"), Map.of(), null)));
        when(originalLanguageService.getVisible()).thenReturn(List.of(
                new PublicReferenceResponse("fa", Map.of("en", "Persian"))));
        when(materialTypeService.getPublic()).thenReturn(List.of(
                new PublicReferenceResponse("PDF", Map.of("en", "PDF document"))));

        mvc.perform(get("/api/v1/public/countries"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].defaultCountry").value(true))
                .andExpect(jsonPath("$[0].visible").doesNotExist())
                .andExpect(jsonPath("$[0].materialsCount").doesNotExist());
        mvc.perform(get("/api/v1/public/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].slug").value("history"));
        mvc.perform(get("/api/v1/public/original-languages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("fa"));
        mvc.perform(get("/api/v1/public/material-types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("PDF"));
    }

    @Test
    void anonymousGetsCountryPhoto() throws Exception {
        UUID id = UUID.randomUUID();
        when(countryCoverService.get(id)).thenReturn(new CoverImage(new byte[]{1, 2, 3}, "image/jpeg"));

        mvc.perform(get("/api/v1/public/countries/{id}/cover", id))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/jpeg"))
                .andExpect(header().string("Cache-Control", "max-age=2592000, public"));
    }
}
