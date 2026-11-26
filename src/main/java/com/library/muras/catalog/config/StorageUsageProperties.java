package com.library.muras.catalog.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

// diskPath: папка на том же диске, где лежат файлы MinIO
@ConfigurationProperties(prefix = "muras.storage")
public record StorageUsageProperties(
        @DefaultValue("/") String diskPath,
        @DefaultValue("10") int lowSpacePercent,
        @DefaultValue("20") int largestFilesLimit
) {
}
