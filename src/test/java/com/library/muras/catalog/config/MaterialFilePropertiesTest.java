package com.library.muras.catalog.config;

import com.library.muras.catalog.enums.MaterialFormat;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;
import org.springframework.util.unit.DataSize;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MaterialFilePropertiesTest {

    @Test
    void bindsLowercaseFormatNames() {
        MapConfigurationPropertySource source = new MapConfigurationPropertySource(Map.of(
                "muras.files.max-size.pdf", "200MB",
                "muras.files.max-size.video", "2GB"));

        MaterialFileProperties properties = new Binder(source)
                .bind("muras.files", MaterialFileProperties.class)
                .get();

        assertThat(properties.maxBytes(MaterialFormat.PDF)).isEqualTo(DataSize.ofMegabytes(200).toBytes());
        assertThat(properties.maxBytes(MaterialFormat.VIDEO)).isEqualTo(DataSize.ofGigabytes(2).toBytes());
        assertThatThrownBy(() -> properties.maxBytes(MaterialFormat.AUDIO)).isInstanceOf(IllegalStateException.class);
    }
}
