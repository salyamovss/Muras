package com.library.muras.common.ratelimit;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimiterTest {

    private final AtomicLong now = new AtomicLong(0);
    private final RateLimiter limiter = new RateLimiter(now::get);

    @Test
    void blocksAfterLimitAndTellsWhenToRetry() {
        for (int i = 0; i < 3; i++) {
            assertThat(limiter.tryAcquire("ip", 3, Duration.ofMinutes(1))).isZero();
        }

        long retryAfter = limiter.tryAcquire("ip", 3, Duration.ofMinutes(1));
        assertThat(retryAfter).isBetween(20L, 21L);
    }

    @Test
    void refillsOverTime() {
        for (int i = 0; i < 3; i++) {
            limiter.tryAcquire("ip", 3, Duration.ofMinutes(1));
        }

        now.addAndGet(Duration.ofSeconds(20).toNanos());

        assertThat(limiter.tryAcquire("ip", 3, Duration.ofMinutes(1))).isZero();
        assertThat(limiter.tryAcquire("ip", 3, Duration.ofMinutes(1))).isPositive();
    }

    @Test
    void keysAreIndependent() {
        limiter.tryAcquire("a", 1, Duration.ofMinutes(1));

        assertThat(limiter.tryAcquire("a", 1, Duration.ofMinutes(1))).isPositive();
        assertThat(limiter.tryAcquire("b", 1, Duration.ofMinutes(1))).isZero();
    }

    @Test
    void forgetsBucketsThatRefilled() {
        limiter.tryAcquire("a", 2, Duration.ofMinutes(1));
        limiter.tryAcquire("b", 2, Duration.ofMinutes(1));
        now.addAndGet(Duration.ofMinutes(1).toNanos());

        limiter.evictIdle();

        assertThat(limiter.size()).isZero();
    }
}
