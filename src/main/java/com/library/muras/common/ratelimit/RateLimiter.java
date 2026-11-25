package com.library.muras.common.ratelimit;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

public class RateLimiter {

    // защита от переполнения памяти, если кто-то перебирает IP
    private static final int MAX_KEYS = 100_000;

    private final Map<String, TokenBucket> buckets = new ConcurrentHashMap<>();
    private final LongSupplier clock;

    public RateLimiter() {
        this(System::nanoTime);
    }

    RateLimiter(LongSupplier clock) {
        this.clock = clock;
    }

    // 0, если можно, иначе сколько секунд подождать
    public long tryAcquire(String key, int limit, Duration period) {
        long now = clock.getAsLong();
        if (buckets.size() >= MAX_KEYS && !buckets.containsKey(key)) {
            evictIdle();
        }
        TokenBucket bucket = buckets.computeIfAbsent(key, k -> new TokenBucket(limit, period, now));
        long waitNanos = bucket.tryConsume(now);
        return waitNanos == 0 ? 0 : Math.max(1, Duration.ofNanos(waitNanos).toSeconds() + 1);
    }

    // полный бакет ничем не отличается от нового, его можно забыть
    public void evictIdle() {
        long now = clock.getAsLong();
        buckets.values().removeIf(bucket -> bucket.isFull(now));
    }

    int size() {
        return buckets.size();
    }
}
