package com.library.muras.notification.dto.request;

import com.library.muras.notification.entity.SupportRequestStatus;
import jakarta.validation.constraints.NotNull;

public record SupportStatusRequest(@NotNull SupportRequestStatus status) {
}
