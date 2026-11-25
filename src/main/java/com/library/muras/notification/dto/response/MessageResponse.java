package com.library.muras.notification.dto.response;

import java.util.List;
import java.util.UUID;

public record MessageResponse(List<UUID> sentTo, List<UUID> withoutEmail) {
}
