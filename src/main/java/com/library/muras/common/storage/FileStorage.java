package com.library.muras.common.storage;

import java.io.InputStream;

public interface FileStorage {

    void put(String key, InputStream content, long size, String contentType);

    // end включительно, как в HTTP Range
    InputStream get(String key, long start, long end);

    InputStream get(String key);

    void delete(String key);
}
