package com.library.muras.notification.dto.response;

import java.util.List;

// email - адрес из настроек, recipients - куда письма уйдут на самом деле
public record SupportSettingsResponse(String email, String defaultEmail, List<String> recipients) {
}
