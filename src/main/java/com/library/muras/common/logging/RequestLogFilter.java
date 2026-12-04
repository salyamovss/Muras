package com.library.muras.common.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLogFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger("http");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long start = System.currentTimeMillis();
        ContentCachingResponseWrapper wrapped = new ContentCachingResponseWrapper(response);
        try {
            chain.doFilter(request, wrapped);
        } finally {
            int status = wrapped.getStatus();
            String query = request.getQueryString();
            String path = request.getRequestURI() + (query != null ? "?" + query : "");
            long ms = System.currentTimeMillis() - start;
            if (status >= 400) {
                String body = new String(wrapped.getContentAsByteArray(), StandardCharsets.UTF_8);
                if (body.length() > 1000) {
                    body = body.substring(0, 1000) + "...";
                }
                if (status >= 500) {
                    log.error("{} {} -> {} ({} ms) {}", request.getMethod(), path, status, ms, body);
                } else {
                    log.warn("{} {} -> {} ({} ms) {}", request.getMethod(), path, status, ms, body);
                }
            } else {
                log.info("{} {} -> {} ({} ms)", request.getMethod(), path, status, ms);
            }
            wrapped.copyBodyToResponse();
        }
    }
}