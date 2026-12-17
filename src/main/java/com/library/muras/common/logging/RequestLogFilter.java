package com.library.muras.common.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLogFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger("http");
    private static final int BODY_LIMIT = 1000;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long start = System.currentTimeMillis();
        BodyHeadResponse wrapped = new BodyHeadResponse(response);
        try {
            chain.doFilter(request, wrapped);
        } finally {
            wrapped.flushWriter();
            int status = wrapped.getStatus();
            String query = request.getQueryString();
            String path = request.getRequestURI() + (query != null ? "?" + query : "");
            long ms = System.currentTimeMillis() - start;
            if (status >= 400) {
                String body = wrapped.bodyHead();
                if (body.length() > BODY_LIMIT) {
                    body = body.substring(0, BODY_LIMIT) + "...";
                }
                if (status >= 500) {
                    log.error("{} {} -> {} ({} ms) {}", request.getMethod(), path, status, ms, body);
                } else {
                    log.warn("{} {} -> {} ({} ms) {}", request.getMethod(), path, status, ms, body);
                }
            } else {
                log.info("{} {} -> {} ({} ms)", request.getMethod(), path, status, ms);
            }
        }
    }

    // Пишет ответ сразу клиенту и запоминает только начало тела для лога.
    // Буферизовать весь ответ нельзя: файлы материалов бывают по 2 ГБ
    private static class BodyHeadResponse extends HttpServletResponseWrapper {

        private final ByteArrayOutputStream head = new ByteArrayOutputStream();
        private ServletOutputStream out;
        private PrintWriter writer;

        BodyHeadResponse(HttpServletResponse response) {
            super(response);
        }

        @Override
        public ServletOutputStream getOutputStream() throws IOException {
            if (out == null) {
                out = new HeadCapturingStream(super.getOutputStream(), head);
            }
            return out;
        }

        @Override
        public PrintWriter getWriter() throws IOException {
            if (writer == null) {
                Charset charset = Charset.forName(getCharacterEncoding(), StandardCharsets.UTF_8);
                writer = new PrintWriter(new OutputStreamWriter(getOutputStream(), charset));
            }
            return writer;
        }

        @Override
        public void flushBuffer() throws IOException {
            flushWriter();
            super.flushBuffer();
        }

        void flushWriter() {
            if (writer != null) {
                writer.flush();
            }
        }

        String bodyHead() {
            return head.toString(StandardCharsets.UTF_8);
        }
    }

    private static class HeadCapturingStream extends ServletOutputStream {

        private final ServletOutputStream delegate;
        private final ByteArrayOutputStream head;

        HeadCapturingStream(ServletOutputStream delegate, ByteArrayOutputStream head) {
            this.delegate = delegate;
            this.head = head;
        }

        @Override
        public void write(int b) throws IOException {
            if (head.size() <= BODY_LIMIT) {
                head.write(b);
            }
            delegate.write(b);
        }

        @Override
        public void write(byte[] b, int off, int len) throws IOException {
            int room = BODY_LIMIT + 1 - head.size();
            if (room > 0) {
                head.write(b, off, Math.min(room, len));
            }
            delegate.write(b, off, len);
        }

        @Override
        public void flush() throws IOException {
            delegate.flush();
        }

        @Override
        public boolean isReady() {
            return delegate.isReady();
        }

        @Override
        public void setWriteListener(WriteListener listener) {
            delegate.setWriteListener(listener);
        }
    }
}
