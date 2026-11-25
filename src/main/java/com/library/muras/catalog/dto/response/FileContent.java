package com.library.muras.catalog.dto.response;

import java.io.InputStream;

// содержимое файла или его части (Range); end включительно
public record FileContent(
        InputStream stream,
        String contentType,
        String fileName,
        long start,
        long end,
        long totalSize,
        boolean partial
) {
    public long length() {
        return end - start + 1;
    }
}
