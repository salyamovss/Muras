package com.library.muras.notification.dto.response;

// qrVersion меняется при каждой замене картинки, сайт добавляет его к ссылке, чтобы не брать старую из кэша
public record SupportPageResponse(Long qrVersion) {
}
