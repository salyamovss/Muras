package com.library.muras.common.ratelimit;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;

// IP берётся из getRemoteAddr: за nginx его подставляет Tomcat из X-Forwarded-For
// (server.forward-headers-strategy=native, доверяет только локальным прокси)
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimiter limiter;
    private final RateLimitProperties properties;

    public RateLimitFilter(RateLimiter limiter, RateLimitProperties properties) {
        this.limiter = limiter;
        this.properties = properties;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !properties.enabled() || HttpMethod.OPTIONS.matches(request.getMethod());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Rule rule = ruleFor(request);
        String key = rule.name() + ":" + request.getRemoteAddr();
        long retryAfter = limiter.tryAcquire(key, rule.limit(), rule.period());
        if (retryAfter > 0) {
            reject(response, retryAfter);
            return;
        }
        chain.doFilter(request, response);
    }

    private Rule ruleFor(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        boolean post = HttpMethod.POST.matches(request.getMethod());
        if (post && path.equals("/auth/login")) {
            return new Rule("login", properties.loginPerMinute(), Duration.ofMinutes(1));
        }
        if (post && path.equals("/auth/refresh")) {
            return new Rule("refresh", properties.refreshPerMinute(), Duration.ofMinutes(1));
        }
        if (post && path.equals("/api/v1/public/support-messages")) {
            return new Rule("support", properties.supportPerHour(), Duration.ofHours(1));
        }
        // эти запросы отправляют письма
        if (post && (path.equals("/api/v1/messages") || path.equals("/api/v1/original-languages/requests")
                || path.matches("/api/v1/support-requests/[^/]+/replies"))) {
            return new Rule("email", properties.emailPerHour(), Duration.ofHours(1));
        }
        return new Rule("api", properties.apiPerMinute(), Duration.ofMinutes(1));
    }

    private static void reject(HttpServletResponse response, long retryAfter) throws IOException {
        response.setStatus(429);
        response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfter));
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(
                "{\"status\":429,\"error\":\"Too Many Requests\",\"message\":\"Too many requests, try again later\"}");
    }

    private record Rule(String name, int limit, Duration period) {
    }
}
