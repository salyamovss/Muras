package com.library.muras.catalog.service;

import org.apache.tika.Tika;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;

// тип определяем по содержимому файла, а не по Content-Type от клиента
@Component
public class FileTypeDetector {

    private final Tika tika = new Tika();

    public String detect(InputStream content, String fileName) throws IOException {
        return tika.detect(content, fileName);
    }
}
