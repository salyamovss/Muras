package com.library.muras.common.ratelimit;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

// лимиты запросов с одного IP; nginx режет грубый поток раньше, здесь защита самого приложения
@ConfigurationProperties(prefix = "muras.rate-limit")
public record RateLimitProperties(
        @DefaultValue("true") boolean enabled,
        @DefaultValue("10") int loginPerMinute,
        @DefaultValue("30") int refreshPerMinute,
        @DefaultValue("20") int emailPerHour,
        @DefaultValue("600") int apiPerMinute,
        @DefaultValue("5") int supportPerHour
) {
}
