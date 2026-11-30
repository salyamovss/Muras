package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.response.PublicAuthorResponse;
import com.library.muras.catalog.service.AuthorService;
import com.library.muras.common.config.SecurityConfig;
import com.library.muras.common.config.jwt.JwtService;
import com.library.muras.common.security.CustomUserDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PublicAuthorController.class)
@Import(SecurityConfig.class)
class PublicAuthorControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean AuthorService authorService;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;

    @Test
    void visitorSeesAuthors() throws Exception {
        when(authorService.getPublicAuthors("ky", "кара", null, 0, 24)).thenReturn(new PageImpl<>(
                List.of(new PublicAuthorResponse("Саякбай Каралаев", 3, "KGZ")), PageRequest.of(0, 24), 1));

        mvc.perform(get("/api/v1/public/authors").param("lang", "ky").param("search", "кара"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Саякбай Каралаев"))
                .andExpect(jsonPath("$.content[0].materialsCount").value(3))
                .andExpect(jsonPath("$.content[0].countryCode").value("KGZ"));
    }

    @Test
    void visitorSeesLetters() throws Exception {
        when(authorService.getLetters("ru")).thenReturn(List.of("А", "С"));

        mvc.perform(get("/api/v1/public/authors/letters").param("lang", "ru"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[1]").value("С"));
    }
}
