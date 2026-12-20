package com.library.muras.notification.controller;

import com.library.muras.common.config.SecurityConfig;
import com.library.muras.common.config.jwt.JwtService;
import com.library.muras.common.security.CustomUserDetailsService;
import com.library.muras.notification.dto.response.SiteContactsResponse;
import com.library.muras.notification.service.SiteContactsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SiteContactsController.class)
@Import(SecurityConfig.class)
class SiteContactsControllerTest {

    private static final SiteContactsResponse CONTACTS = new SiteContactsResponse(
            "info@muras.kg", "+996 555 000 000", new SiteContactsResponse.Address("Бишкек", "Бишкек", "Bishkek"));

    @Autowired MockMvc mvc;
    @MockitoBean SiteContactsService contactsService;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;

    @Test
    void anonymousSeesContacts() throws Exception {
        when(contactsService.get()).thenReturn(CONTACTS);

        mvc.perform(get("/api/v1/public/contacts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value("+996 555 000 000"))
                .andExpect(jsonPath("$.address.en").value("Bishkek"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCannotChangeContacts() throws Exception {
        mvc.perform(put("/api/v1/settings/contacts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"+996 555 000 000\"}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(contactsService);
    }

    @Test
    @WithMockUser(roles = "SUPERADMIN")
    void invalidEmailIsRejected() throws Exception {
        mvc.perform(put("/api/v1/settings/contacts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(contactsService);
    }

    @Test
    @WithMockUser(roles = "SUPERADMIN")
    void superadminChangesContacts() throws Exception {
        when(contactsService.update(any())).thenReturn(CONTACTS);

        mvc.perform(put("/api/v1/settings/contacts").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"info@muras.kg","phone":"+996 555 000 000",
                                 "address":{"ky":"Бишкек","ru":"Бишкек","en":"Bishkek"}}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("info@muras.kg"));
    }
}
