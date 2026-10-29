
package com.library.muras.auth.jwt;


import com.library.muras.auth.jwt.JwtService;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;


import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;


import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        // Если JWT отсутствует, продолжаем цепочку.
        // Доступ к защищённым эндпоинтам проверит Spring Security.
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7).trim();

        if (token.isEmpty()) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            // Не перезаписываем уже установленную аутентификацию.
            if (SecurityContextHolder.getContext().getAuthentication() != null) {
                filterChain.doFilter(request, response);
                return;
            }

            // Проверяем подпись и срок действия JWT.
            if (jwtService.validateToken(token)) {

                // Получаем username из проверенного JWT.
                String username = jwtService.extractUsername(token);

                if (username != null) {

                    // Загружаем пользователя и актуальные authorities из БД.
                    UserDetails userDetails =
                            userDetailsService.loadUserByUsername(username);

                    // Не допускаем отключённые аккаунты.
                    if (userDetails.isEnabled()) {

                        // Создаём аутентификацию с актуальными ролями пользователя.
                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(
                                        userDetails,
                                        null,
                                        userDetails.getAuthorities()
                                );

                        authentication.setDetails(
                                new WebAuthenticationDetailsSource()
                                        .buildDetails(request)
                        );

                        // Делаем пользователя аутентифицированным
                        // для текущего запроса.
                        SecurityContextHolder.getContext()
                                .setAuthentication(authentication);
                    }
                }
            }

        } catch (JwtException
                 | IllegalArgumentException
                 | UsernameNotFoundException exception) {

            // При некорректном JWT или отсутствии пользователя
            // запрос не считается аутентифицированным.
            SecurityContextHolder.clearContext();
        }

        // Передаём запрос следующему фильтру.
        filterChain.doFilter(request, response);
    }

}
