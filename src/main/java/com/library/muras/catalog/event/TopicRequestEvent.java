package com.library.muras.catalog.event;

import java.util.UUID;

// запрос темы создан, выполнен или отклонён
public record TopicRequestEvent(UUID requestId) {
}
