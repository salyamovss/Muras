package com.library.muras.seo.controller;

import com.library.muras.common.config.SecurityConfig;
import com.library.muras.common.config.jwt.JwtService;
import com.library.muras.common.security.CustomUserDetailsService;
import com.library.muras.seo.service.PageHeadService;
import com.library.muras.seo.service.SitemapService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SeoController.class)
@Import(SecurityConfig.class)
class SeoControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean PageHeadService pageHeadService;
    @MockitoBean SitemapService sitemapService;
    @MockitoBean JwtService jwtService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;

    @Test
    void anonymousGetsSitemap() throws Exception {
        when(sitemapService.render("http://localhost")).thenReturn("<urlset/>");

        mvc.perform(get("/api/v1/public/sitemap.xml"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/xml;charset=UTF-8"))
                .andExpect(content().string("<urlset/>"));
    }

    @Test
    void anonymousGetsPageHead() throws Exception {
        when(pageHeadService.render("/about?lang=ky", "http://localhost")).thenReturn("<title>Биз жөнүндө</title>");

        mvc.perform(get("/api/v1/public/page-head").header("X-Page-Uri", "/about?lang=ky"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("text/html;charset=UTF-8"))
                .andExpect(content().string("<title>Биз жөнүндө</title>"));
    }
}
