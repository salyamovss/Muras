package com.library.muras.catalog.enums;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;

// формат основного файла; имя совпадает с кодом в material_types
public enum MaterialFormat {
    PDF(Set.of("application/pdf")),
    IMAGE(Set.of("image/jpeg", "image/png")),
    AUDIO(Set.of("audio/mpeg", "audio/vnd.wave", "audio/x-wav", "audio/wav", "audio/ogg", "audio/vorbis",
            "audio/mp4", "audio/x-m4a")),
    VIDEO(Set.of("video/mp4", "video/quicktime", "video/webm", "video/x-matroska"));

    private final Set<String> contentTypes;

    MaterialFormat(Set<String> contentTypes) {
        this.contentTypes = contentTypes;
    }

    public Set<String> contentTypes() {
        return contentTypes;
    }

    public static Optional<MaterialFormat> fromContentType(String contentType) {
        return Arrays.stream(values())
                .filter(format -> format.contentTypes.contains(contentType))
                .findFirst();
    }
}
