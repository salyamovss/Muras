package com.library.muras.catalog.service;

import com.library.muras.catalog.enums.MaterialFormat;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class FileTypeDetectorTest {

    private final FileTypeDetector detector = new FileTypeDetector();

    static Stream<Arguments> files() {
        return Stream.of(
                Arguments.of("book.pdf", ascii("%PDF-1.7\n"), MaterialFormat.PDF),
                Arguments.of("photo.png", FileSamples.PNG, MaterialFormat.IMAGE),
                Arguments.of("photo.jpg", FileSamples.JPEG, MaterialFormat.IMAGE),
                Arguments.of("song.mp3", ascii("ID3\u0003\u0000\u0000\u0000\u0000\u0000\u0000"), MaterialFormat.AUDIO),
                Arguments.of("record.wav", ascii("RIFF\u0000\u0000\u0000\u0000WAVEfmt "), MaterialFormat.AUDIO),
                Arguments.of("film.mp4", FileSamples.MP4, MaterialFormat.VIDEO),
                // расширение не важно, смотрим на содержимое
                Arguments.of("scan.pdf", FileSamples.PNG, MaterialFormat.IMAGE),
                Arguments.of("notes.pdf", ascii("just some text"), null),
                Arguments.of("setup.pdf", new byte[]{'M', 'Z', (byte) 0x90, 0, 3, 0}, null)
        );
    }

    @ParameterizedTest
    @MethodSource("files")
    void detectsFormatByContent(String name, byte[] content, MaterialFormat expected) throws Exception {
        String contentType = detector.detect(new ByteArrayInputStream(content), name);

        assertThat(MaterialFormat.fromContentType(contentType)).isEqualTo(Optional.ofNullable(expected));
    }

    private static byte[] ascii(String value) {
        return value.getBytes(StandardCharsets.ISO_8859_1);
    }
}
