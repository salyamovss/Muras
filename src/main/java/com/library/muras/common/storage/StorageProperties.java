package com.library.muras.common.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "storage.s3")
public record StorageProperties(
        String endpoint,
        String region,
        String accessKey,
        String secretKey,
        String bucket,
        boolean pathStyleAccess,
        boolean createBucket,
        // Cloudflare R2 rejects the chunked uploads the SDK sends by default
        boolean chunkedEncoding
) {
}
