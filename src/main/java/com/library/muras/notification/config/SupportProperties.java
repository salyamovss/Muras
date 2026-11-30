package com.library.muras.notification.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

// адрес по умолчанию для обращений с сайта; суперадмин может задать другой в настройках
@ConfigurationProperties(prefix = "app.support")
public record SupportProperties(String email) {
}
