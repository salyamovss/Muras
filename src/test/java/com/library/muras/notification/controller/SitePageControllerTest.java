package com.library.muras.notification.controller;

import com.library.muras.common.config.SecurityConfig;
import com.library.muras.common.config.jwt.JwtService;
import com.library.muras.common.security.CustomUserDetailsService;
import com.library.muras.notification.dto.SitePageContent;
import com.library.muras.notification.dto.SitePageTexts;
import com.library.muras.notification.service.SitePageService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SitePageController.class)
@Import(SecurityConfig.class)
class SitePageControllerTest {

    private static final SitePageTexts TEXTS = new SitePageTexts(null,
            new SitePageContent("О нас", "Мурас", List.of(new SitePageContent.Section("Цель", "Собрать")), Map.of()),
            null);

    @Autowired MockMvc mvc;
    @MockitoBean SitePageService pageService;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;

    @Test
    void anonymousReadsPage() throws Exception {
        when(pageService.get("about")).thenReturn(TEXTS);

        mvc.perform(get("/api/v1/public/pages/about"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ru.title").value("О нас"))
                .andExpect(jsonPath("$.ru.sections[0].text").value("Собрать"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCannotChangePage() throws Exception {
        mvc.perform(put("/api/v1/settings/pages/about").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ru\":{\"title\":\"О нас\"}}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(pageService);
    }

    @Test
    @WithMockUser(roles = "SUPERADMIN")
    void tooLongTitleIsRejected() throws Exception {
        mvc.perform(put("/api/v1/settings/pages/about").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ru\":{\"title\":\"" + "а".repeat(301) + "\"}}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(pageService);
    }

    @Test
    @WithMockUser(roles = "SUPERADMIN")
    void superadminChangesPage() throws Exception {
        when(pageService.update(eq("about"), any())).thenReturn(TEXTS);

        mvc.perform(put("/api/v1/settings/pages/about").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ru\":{\"title\":\"О нас\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ru.lead").value("Мурас"));
    }
}
