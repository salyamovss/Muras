package com.library.muras.catalog.config;

import com.library.muras.catalog.enums.MaterialFormat;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

import java.util.EnumMap;
import java.util.Map;

@ConfigurationProperties(prefix = "muras.files")
public record MaterialFileProperties(Map<MaterialFormat, DataSize> maxSize) {

    public MaterialFileProperties {
        maxSize = maxSize == null ? new EnumMap<>(MaterialFormat.class) : new EnumMap<>(maxSize);
    }

    public long maxBytes(MaterialFormat format) {
        DataSize size = maxSize.get(format);
        if (size == null) {
            throw new IllegalStateException("No max size configured for " + format);
        }
        return size.toBytes();
    }
}
