package com.library.muras.common.ratelimit;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimitFilterTest {

    private final RateLimitProperties properties = new RateLimitProperties(true, 2, 30, 1, 100, 1);
    private final RateLimitFilter filter = new RateLimitFilter(new RateLimiter(), properties);

    @Test
    void limitsLoginPerIp() throws Exception {
        assertThat(call("POST", "/auth/login", "1.1.1.1").getStatus()).isEqualTo(200);
        assertThat(call("POST", "/auth/login", "1.1.1.1").getStatus()).isEqualTo(200);

        MockHttpServletResponse blocked = call("POST", "/auth/login", "1.1.1.1");
        assertThat(blocked.getStatus()).isEqualTo(429);
        assertThat(blocked.getHeader("Retry-After")).isNotBlank();
        assertThat(blocked.getContentAsString()).contains("Too many requests");

        assertThat(call("POST", "/auth/login", "2.2.2.2").getStatus()).isEqualTo(200);
    }

    @Test
    void loginLimitDoesNotBlockTheCatalog() throws Exception {
        for (int i = 0; i < 3; i++) {
            call("POST", "/auth/login", "1.1.1.1");
        }

        assertThat(call("GET", "/api/v1/public/materials", "1.1.1.1").getStatus()).isEqualTo(200);
    }

    @Test
    void limitsEmailSendingEndpoints() throws Exception {
        assertThat(call("POST", "/api/v1/messages", "1.1.1.1").getStatus()).isEqualTo(200);
        assertThat(call("POST", "/api/v1/original-languages/requests", "1.1.1.1").getStatus()).isEqualTo(429);
        assertThat(call("GET", "/api/v1/messages/recipients", "1.1.1.1").getStatus()).isEqualTo(200);
    }

    @Test
    void limitsSupportFormSeparately() throws Exception {
        assertThat(call("POST", "/api/v1/public/support-messages", "1.1.1.1").getStatus()).isEqualTo(200);
        assertThat(call("POST", "/api/v1/public/support-messages", "1.1.1.1").getStatus()).isEqualTo(429);
        assertThat(call("POST", "/api/v1/messages", "1.1.1.1").getStatus()).isEqualTo(200);
    }

    @Test
    void doesNothingWhenDisabled() throws Exception {
        RateLimitFilter disabled = new RateLimitFilter(new RateLimiter(), new RateLimitProperties(false, 1, 1, 1, 1, 1));

        for (int i = 0; i < 3; i++) {
            MockHttpServletResponse response = new MockHttpServletResponse();
            disabled.doFilter(request("POST", "/auth/login", "1.1.1.1"), response, new MockFilterChain());
            assertThat(response.getStatus()).isEqualTo(200);
        }
    }

    private MockHttpServletResponse call(String method, String path, String ip) throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request(method, path, ip), response, new MockFilterChain());
        return response;
    }

    private static MockHttpServletRequest request(String method, String path, String ip) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        request.setRemoteAddr(ip);
        return request;
    }
}
