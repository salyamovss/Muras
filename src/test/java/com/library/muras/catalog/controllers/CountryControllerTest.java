package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.response.CountryResponse;
import com.library.muras.catalog.service.CountryCoverService;
import com.library.muras.catalog.service.CountryService;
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

@WebMvcTest(CountryController.class)
@Import(SecurityConfig.class)
class CountryControllerTest {

    private static final String BODY = """
            {"code":"KGZ","names":{"ky":"Кыргызстан","ru":"Кыргызстан","en":"Kyrgyzstan"}}
            """;

    @Autowired MockMvc mvc;
    @MockitoBean CountryService countryService;
    @MockitoBean CountryCoverService countryCoverService;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;

    private static CountryResponse kyrgyzstan(UUID id) {
        return new CountryResponse(id, "KGZ", Map.of("en", "Kyrgyzstan"), 1L, true, true, 12);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminSeesCountriesWithCounts() throws Exception {
        when(countryService.search("kg")).thenReturn(List.of(kyrgyzstan(UUID.randomUUID())));

        mvc.perform(get("/api/v1/countries").param("search", "kg"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("KGZ"))
                .andExpect(jsonPath("$[0].defaultCountry").value(true))
                .andExpect(jsonPath("$[0].materialsCount").value(12));
    }

    @Test
    @WithMockUser(authorities = {"ROLE_SUPERADMIN", "DICTIONARY_MANAGE"})
    void superadminCreatesCountry() throws Exception {
        when(countryService.create(any())).thenReturn(kyrgyzstan(UUID.randomUUID()));

        mvc.perform(post("/api/v1/countries").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_SUPERADMIN", "DICTIONARY_MANAGE"})
    void codeMustBeIsoAlpha3() throws Exception {
        mvc.perform(post("/api/v1/countries").contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.replace("KGZ", "kg")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").exists());
        verifyNoInteractions(countryService);
    }

    @Test
    @WithMockUser(authorities = {"ROLE_SUPERADMIN", "DICTIONARY_MANAGE"})
    void superadminChangesDefaultCountry() throws Exception {
        UUID id = UUID.randomUUID();
        when(countryService.makeDefault(id)).thenReturn(kyrgyzstan(id));

        mvc.perform(put("/api/v1/countries/" + id + "/default"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.defaultCountry").value(true));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCannotChangeCountries() throws Exception {
        UUID id = UUID.randomUUID();

        mvc.perform(post("/api/v1/countries").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/v1/countries/" + id + "/default")).andExpect(status().isForbidden());
        mvc.perform(patch("/api/v1/countries/" + id + "/visibility").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"visible\":false}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/countries/" + id)).andExpect(status().isForbidden());
        verifyNoInteractions(countryService);
    }

    @Test
    @WithMockUser(authorities = {"ROLE_SUPERADMIN", "DICTIONARY_MANAGE"})
    void superadminUploadsPhoto() throws Exception {
        UUID id = UUID.randomUUID();
        when(countryCoverService.upload(eq(id), any())).thenReturn(kyrgyzstan(id));
        MockMultipartFile file = new MockMultipartFile("file", "kyrgyzstan.jpg", "image/jpeg", new byte[]{1, 2, 3});

        mvc.perform(multipart("/api/v1/countries/{id}/cover", id).file(file).with(r -> {
                    r.setMethod("PUT");
                    return r;
                }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.coverVersion").value(1));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCannotChangePhoto() throws Exception {
        mvc.perform(delete("/api/v1/countries/{id}/cover", UUID.randomUUID()))
                .andExpect(status().isForbidden());
        verifyNoInteractions(countryCoverService);
    }

    @Test
    void anonymousCannotReadAdminList() throws Exception {
        mvc.perform(get("/api/v1/countries")).andExpect(status().isUnauthorized());
    }
}
