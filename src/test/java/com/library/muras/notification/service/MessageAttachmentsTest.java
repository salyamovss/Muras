package com.library.muras.notification.service;

import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.service.FileTypeDetector;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MessageAttachmentsTest {

    private final MessageAttachments attachments = new MessageAttachments(new FileTypeDetector());

    @Test
    void readsAllowedFiles() {
        List<EmailAttachment> result = attachments.read(List.of(
                file("C:\\Users\\aigine\\План.txt", "план работ".getBytes(StandardCharsets.UTF_8)),
                file("scan.PDF", "%PDF-1.4\n".getBytes(StandardCharsets.US_ASCII))));

        assertThat(result).extracting(EmailAttachment::fileName).containsExactly("План.txt", "scan.PDF");
        assertThat(result.get(1).contentType()).isEqualTo("application/pdf");
    }

    @Test
    void noFilesIsFine() {
        assertThat(attachments.read(null)).isEmpty();
        assertThat(attachments.read(List.of(file("empty.pdf", new byte[0])))).isEmpty();
    }

    @Test
    void rejectsUnknownExtension() {
        assertThatThrownBy(() -> attachments.read(List.of(file("setup.exe", new byte[]{1}))))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void rejectsProgramRenamedToPdf() {
        byte[] exe = {'M', 'Z', (byte) 0x90, 0, 3, 0, 0, 0, 4, 0, 0, 0, (byte) 0xFF, (byte) 0xFF, 0, 0};
        assertThatThrownBy(() -> attachments.read(List.of(file("akt.pdf", exe))))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void rejectsTooManyFiles() {
        List<MultipartFile> files = Collections.nCopies(MessageAttachments.MAX_FILES + 1, file("a.txt", new byte[]{1}));
        assertThatThrownBy(() -> attachments.read(files)).isInstanceOf(BadRequestException.class);
    }

    @Test
    void rejectsLargeFile() {
        byte[] big = new byte[(int) MessageAttachments.MAX_FILE_SIZE + 1];
        assertThatThrownBy(() -> attachments.read(List.of(file("big.txt", big))))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void rejectsTooLargeTotal() {
        byte[] eight = new byte[8 * 1024 * 1024];
        assertThatThrownBy(() -> attachments.read(List.of(file("a.txt", eight), file("b.txt", eight))))
                .isInstanceOf(BadRequestException.class);
    }

    private static MockMultipartFile file(String name, byte[] content) {
        return new MockMultipartFile("files", name, "application/octet-stream", content);
    }
}
