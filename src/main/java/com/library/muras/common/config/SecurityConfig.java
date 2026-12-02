package com.library.muras.common.config;

import com.library.muras.auth.dal.enums.Permission;
import com.library.muras.common.config.jwt.JwtAuthenticationFilter;
import com.library.muras.common.security.CustomUserDetailsService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.authorization.AuthorityAuthorizationManager;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationManagers;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.io.IOException;
import java.security.SecureRandom;
import java.util.List;

@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomUserDetailsService customUserDetailsService;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Value("${cors.allowed-origins}")
    private List<String> allowedOrigins;

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(headers -> headers
                        .referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.NO_REFERRER)))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) ->
                                writeError(response, HttpServletResponse.SC_UNAUTHORIZED,
                                        "Unauthorized", unauthorizedMessage(authException)))
                        .accessDeniedHandler((request, response, accessDeniedException) ->
                                writeError(response, HttpServletResponse.SC_FORBIDDEN,
                                        "Forbidden", "Access denied")))
                .authorizeHttpRequests(auth -> auth
                        // auth
                        .requestMatchers(HttpMethod.POST, "/auth/login", "/auth/refresh", "/auth/logout").permitAll()
                        .requestMatchers("/actuator/health", "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/auth/register").hasAuthority(Permission.USER_MANAGE.name())
                        .requestMatchers("/users/**").hasAuthority(Permission.USER_MANAGE.name())
                        // шаблоны доступа: смотреть может тот, кто управляет пользователями, менять только суперадмин
                        .requestMatchers(HttpMethod.GET, "/api/v1/permission-templates/**")
                                .hasAuthority(Permission.USER_MANAGE.name())
                        .requestMatchers("/api/v1/permission-templates/**")
                                .access(superadminWith(Permission.USER_MANAGE))
                        .requestMatchers(HttpMethod.GET, "/auth/me").authenticated()

                        .requestMatchers(HttpMethod.POST, "/api/v1/original-languages/requests").hasRole("ADMIN")
                        // справочники: читают админы и суперадмин, меняет тот, у кого есть право на справочники.
                        // Сайт берёт видимые записи из /api/v1/public/**
                        .requestMatchers(HttpMethod.GET,
                                "/api/v1/countries/**",
                                "/api/v1/categories/**",
                                "/api/v1/original-languages/**",
                                "/api/v1/material-types/**").hasAnyRole("ADMIN", "SUPERADMIN")
                        .requestMatchers(
                                "/api/v1/countries/**",
                                "/api/v1/categories/**",
                                "/api/v1/original-languages/**").hasAuthority(Permission.DICTIONARY_MANAGE.name())

                        // публичный каталог для сайта (появится вместе со списками); только чтение
                        .requestMatchers(HttpMethod.GET, "/api/v1/public/**").permitAll()
                        // форма «Поддержать проект»; от спама защищают лимит по IP и скрытое поле
                        .requestMatchers(HttpMethod.POST, "/api/v1/public/support-messages").permitAll()

                        // materials: частные правила раньше общих.
                        // Здесь проверяются роль и права пользователя,
                        // а владелец и статус материала проверяются в MaterialService.
                        .requestMatchers(HttpMethod.POST,
                                "/api/v1/catalog/materials/*/approve",
                                "/api/v1/catalog/materials/*/reject",
                                "/api/v1/catalog/materials/*/deletion-request/approve",
                                "/api/v1/catalog/materials/*/unpublish",
                                "/api/v1/catalog/materials/*/restore",
                                "/api/v1/catalog/materials/*/return-to-author",
                                "/api/v1/catalog/materials/*/deletion-request/reject").hasRole("SUPERADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/catalog/materials/*/remarks").hasRole("SUPERADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/catalog/materials/*/remarks/*").hasRole("SUPERADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/catalog/materials")
                                .access(adminWith(Permission.MATERIAL_EDIT))
                        .requestMatchers(HttpMethod.POST, "/api/v1/catalog/materials/bulk-submit")
                                .access(adminWith(Permission.MATERIAL_SUBMIT))
                        .requestMatchers(HttpMethod.POST,
                                "/api/v1/catalog/materials/*/submit",
                                "/api/v1/catalog/materials/*/deletion-request")
                                .access(adminWith(Permission.MATERIAL_SUBMIT))
                        .requestMatchers(HttpMethod.POST, "/api/v1/catalog/materials/*/files")
                                .hasAuthority(Permission.MATERIAL_EDIT.name())
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/catalog/materials/*/files/*")
                                .hasAuthority(Permission.MATERIAL_EDIT.name())
                        .requestMatchers(HttpMethod.PUT, "/api/v1/catalog/materials/*")
                                .hasAuthority(Permission.MATERIAL_EDIT.name())
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/catalog/materials/*")
                                .hasAuthority(Permission.MATERIAL_EDIT.name())
                        .requestMatchers(HttpMethod.GET,
                                "/api/v1/catalog/materials/*/review",
                                "/api/v1/catalog/materials/*/reviews",
                                "/api/v1/catalog/review-requests/my")
                                .hasAuthority(Permission.REQUEST_HISTORY_VIEW.name())
                        .requestMatchers("/api/v1/catalog/translations/**").hasAnyRole("ADMIN", "SUPERADMIN")
                        .requestMatchers("/api/v1/catalog/review-requests").hasRole("SUPERADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/catalog/materials").hasRole("SUPERADMIN")
                        .requestMatchers("/api/v1/catalog/materials/**").hasAnyRole("ADMIN", "SUPERADMIN")

                        // удалять навсегда может только суперадмин
                        .requestMatchers(HttpMethod.GET, "/api/v1/storage/**")
                                .hasAuthority(Permission.STORAGE_VIEW.name())
                        .requestMatchers("/api/v1/storage/**").access(superadminWith(Permission.STORAGE_VIEW))
                        .requestMatchers("/api/v1/settings/**").hasRole("SUPERADMIN")
                        .requestMatchers("/api/v1/support-requests/**").hasRole("SUPERADMIN")
                        .requestMatchers("/api/v1/recommendations/**")
                                .hasAuthority(Permission.RECOMMENDATION_MANAGE.name())

                        .requestMatchers("/api/v1/notifications/**").hasAnyRole("ADMIN", "SUPERADMIN")

                        // переписка админов и суперадминов по почте
                        .requestMatchers("/api/v1/messages/**").hasAnyRole("ADMIN", "SUPERADMIN")

                        .requestMatchers("/error").permitAll()

                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    private static AuthorizationManager<RequestAuthorizationContext> superadminWith(Permission permission) {
        return AuthorizationManagers.allOf(
                AuthorityAuthorizationManager.hasRole("SUPERADMIN"),
                AuthorityAuthorizationManager.hasAuthority(permission.name()));
    }

    private static AuthorizationManager<RequestAuthorizationContext> adminWith(Permission permission) {
        return AuthorizationManagers.allOf(
                AuthorityAuthorizationManager.hasRole("ADMIN"),
                AuthorityAuthorizationManager.hasAuthority(permission.name()));
    }

    // фильтр уже стоит в цепочке Security, отдельно в сервлет-контейнер его регистрировать не нужно
    @Bean
    FilterRegistrationBean<JwtAuthenticationFilter> jwtFilterRegistration(JwtAuthenticationFilter filter) {
        FilterRegistrationBean<JwtAuthenticationFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(allowedOrigins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider daoAuthenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(customUserDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public SecureRandom secureRandom() {
        return new SecureRandom();
    }

    private static String unauthorizedMessage(AuthenticationException e) {
        if (e instanceof BadCredentialsException) {
            return "Invalid username or password";
        }
        if (e instanceof LockedException) {
            return "Account temporarily locked";
        }
        if (e instanceof DisabledException) {
            return "Account disabled";
        }
        return "Authentication required or token invalid";
    }

    private static void writeError(HttpServletResponse response, int status, String error, String message)
            throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(
                "{\"status\":" + status + ",\"error\":\"" + error + "\",\"message\":\"" + message + "\"}");
    }
}