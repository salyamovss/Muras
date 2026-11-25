package com.library.muras.auth.controller;

import com.library.muras.auth.service.LoginAttemptService;
import com.library.muras.auth.service.RefreshTokenService;
import com.library.muras.auth.service.UserService;
import com.library.muras.common.config.SecurityConfig;
import com.library.muras.common.config.jwt.JwtService;
import com.library.muras.common.security.CustomUserDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean AuthenticationManager authenticationManager;
    @MockitoBean UserService userService;
    @MockitoBean JwtService jwtService;
    @MockitoBean RefreshTokenService refreshTokenService;
    @MockitoBean LoginAttemptService loginAttemptService;
    @MockitoBean CustomUserDetailsService customUserDetailsService;

    @Test
    void loginWithoutUsernameIsBadRequest() throws Exception {
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"secret123\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(authenticationManager, loginAttemptService);
    }

    @Test
    void tooLongPasswordIsRejectedBeforeHashing() throws Exception {
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"" + "a".repeat(5000) + "\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(authenticationManager);
    }

    @Test
    void wrongPasswordCountsAsFailedAttempt() throws Exception {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("bad"));

        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"wrong-pass\"}"))
                .andExpect(status().isUnauthorized());
        verify(loginAttemptService).recordFailure("admin");
    }

    @Test
    void responsesCarrySecurityHeaders() throws Exception {
        mvc.perform(get("/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Referrer-Policy", "no-referrer"));
    }

    @Test
    void registerNeedsUserManagement() throws Exception {
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(userService);
    }
}
