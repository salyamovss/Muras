package com.library.muras.catalog.controllers;

import com.library.muras.catalog.service.TopicRequestService;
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

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TopicRequestController.class)
@Import(SecurityConfig.class)
class TopicRequestControllerTest {

    private static final String URL = "/api/v1/topic-requests";

    @Autowired MockMvc mvc;
    @MockitoBean TopicRequestService topicRequestService;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "MATERIAL_EDIT"})
    void adminCreatesRequest() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Охота\"}"))
                .andExpect(status().isCreated());
        verify(topicRequestService).create(any());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "MATERIAL_EDIT"})
    void nameIsRequired() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\" \"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(topicRequestService);
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "MATERIAL_EDIT", "DICTIONARY_MANAGE"})
    void adminCannotAnswer() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isForbidden());
        mvc.perform(post(URL + "/" + UUID.randomUUID() + "/decline")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Нет\"}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(topicRequestService);
    }

    @Test
    @WithMockUser(authorities = {"ROLE_SUPERADMIN", "DICTIONARY_MANAGE"})
    void superadminDeclinesWithReason() throws Exception {
        UUID id = UUID.randomUUID();
        mvc.perform(post(URL + "/" + id + "/decline")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Есть похожая\"}"))
                .andExpect(status().isNoContent());
        verify(topicRequestService).decline(id, "Есть похожая");
    }
}
