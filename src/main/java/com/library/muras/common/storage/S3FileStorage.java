package com.library.muras.common.storage;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

import java.io.InputStream;

@Slf4j
@RequiredArgsConstructor
public class S3FileStorage implements FileStorage {

    private final S3Client s3;
    private final StorageProperties properties;

    @EventListener(ApplicationReadyEvent.class)
    public void ensureBucket() {
        if (!properties.createBucket()) {
            return;
        }
        try {
            s3.headBucket(b -> b.bucket(properties.bucket()));
        } catch (NoSuchBucketException e) {
            s3.createBucket(b -> b.bucket(properties.bucket()));
            log.info("Created storage bucket {}", properties.bucket());
        } catch (SdkException e) {
            // приложение должно подняться и без хранилища, загрузка файлов просто будет падать
            log.warn("File storage is not available: {}", e.getMessage());
        }
    }

    @Override
    public void put(String key, InputStream content, long size, String contentType) {
        try {
            s3.putObject(b -> b.bucket(properties.bucket()).key(key).contentType(contentType).contentLength(size),
                    RequestBody.fromInputStream(content, size));
        } catch (SdkException e) {
            throw new StorageException("Failed to store file " + key, e);
        }
    }

    @Override
    public InputStream get(String key, long start, long end) {
        return fetch(GetObjectRequest.builder()
                .bucket(properties.bucket())
                .key(key)
                .range("bytes=" + start + "-" + end)
                .build());
    }

    @Override
    public InputStream get(String key) {
        return fetch(GetObjectRequest.builder().bucket(properties.bucket()).key(key).build());
    }

    @Override
    public void delete(String key) {
        try {
            s3.deleteObject(b -> b.bucket(properties.bucket()).key(key));
        } catch (SdkException e) {
            throw new StorageException("Failed to delete file " + key, e);
        }
    }

    private InputStream fetch(GetObjectRequest request) {
        try {
            return s3.getObject(request);
        } catch (NoSuchKeyException e) {
            throw new StorageException("File is missing in storage: " + request.key(), e);
        } catch (SdkException e) {
            throw new StorageException("Failed to read file " + request.key(), e);
        }
    }
}
