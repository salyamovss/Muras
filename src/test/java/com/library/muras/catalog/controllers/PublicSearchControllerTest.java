package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.response.SearchSuggestionsResponse;
import com.library.muras.catalog.dto.response.SearchSuggestionsResponse.MaterialSuggestion;
import com.library.muras.catalog.service.SearchService;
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

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PublicSearchController.class)
@Import(SecurityConfig.class)
class PublicSearchControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean SearchService searchService;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;

    @Test
    void anonymousGetsSuggestions() throws Exception {
        when(searchService.suggest("манас", "ky")).thenReturn(new SearchSuggestionsResponse(
                List.of(new MaterialSuggestion("manas", "Манас эпосу", "PDF", "Саякбай Каралаев", "XIX век")),
                List.of(), List.of("Саякбай Каралаев")));

        mvc.perform(get("/api/v1/public/search/suggestions").param("q", "манас").param("lang", "ky"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.materials[0].slug").value("manas"))
                .andExpect(jsonPath("$.authors[0]").value("Саякбай Каралаев"));
    }

    @Test
    void emptyQueryIsAllowed() throws Exception {
        when(searchService.suggest("", null)).thenReturn(SearchSuggestionsResponse.empty());

        mvc.perform(get("/api/v1/public/search/suggestions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.materials").isEmpty());
    }
}
