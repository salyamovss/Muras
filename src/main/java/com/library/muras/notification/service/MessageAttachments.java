package com.library.muras.notification.service;

import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.ErrorCode;
import com.library.muras.catalog.service.FileTypeDetector;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

// почтовые серверы обычно не пропускают письма больше 25 МБ,
// поэтому держим запас на кодирование вложений (base64 даёт +33%)
@Component
@RequiredArgsConstructor
public class MessageAttachments {

    public static final int MAX_FILES = 5;
    public static final long MAX_FILE_SIZE = 10L * 1024 * 1024;
    public static final long MAX_TOTAL_SIZE = 15L * 1024 * 1024;

    static final Set<String> EXTENSIONS = Set.of(
            "pdf", "doc", "docx", "odt", "rtf", "txt",
            "xls", "xlsx", "ods", "csv",
            "ppt", "pptx", "odp",
            "jpg", "jpeg", "png", "gif", "webp",
            "zip");

    private static final Set<String> BLOCKED_TYPES = Set.of(
            "application/x-msdownload", "application/x-dosexec", "application/x-executable",
            "application/x-elf", "application/x-sh", "application/x-bat", "application/java-archive",
            "application/x-msi", "text/html", "application/javascript");

    private final FileTypeDetector fileTypeDetector;

    public List<EmailAttachment> read(List<MultipartFile> files) {
        List<MultipartFile> present = files == null ? List.of()
                : files.stream().filter(f -> f != null && !f.isEmpty()).toList();
        if (present.size() > MAX_FILES) {
            throw new BadRequestException(ErrorCode.ATTACHMENTS_TOO_MANY,
                    "No more than " + MAX_FILES + " files can be attached", Map.of("max", MAX_FILES));
        }

        long total = 0;
        List<EmailAttachment> attachments = new ArrayList<>();
        for (MultipartFile file : present) {
            String name = fileName(file);
            if (file.getSize() > MAX_FILE_SIZE) {
                throw new BadRequestException(ErrorCode.ATTACHMENT_TOO_LARGE, "File is larger than 10 MB: " + name,
                        Map.of("name", name, "maxMb", 10));
            }
            total += file.getSize();
            if (total > MAX_TOTAL_SIZE) {
                throw new BadRequestException(ErrorCode.ATTACHMENTS_TOO_LARGE, "Attachments together must not exceed 15 MB");
            }
            attachments.add(toAttachment(file, name));
        }
        return attachments;
    }

    private EmailAttachment toAttachment(MultipartFile file, String name) {
        String extension = StringUtils.getFilenameExtension(name);
        if (extension == null || !EXTENSIONS.contains(extension.toLowerCase(Locale.ROOT))) {
            throw new BadRequestException(ErrorCode.ATTACHMENT_TYPE_BLOCKED,
                    "This file type cannot be attached: " + name, Map.of("name", name));
        }
        try (InputStream in = file.getInputStream()) {
            String type = fileTypeDetector.detect(in, name);
            if (BLOCKED_TYPES.contains(type)) {
                throw new BadRequestException(ErrorCode.ATTACHMENT_TYPE_BLOCKED,
                    "This file type cannot be attached: " + name, Map.of("name", name));
            }
            return new EmailAttachment(name, type, file.getBytes());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // браузер может прислать полный путь, а символы перевода строки попали бы в заголовки письма
    private static String fileName(MultipartFile file) {
        String original = file.getOriginalFilename();
        String name = original == null ? "" : StringUtils.getFilename(original.replace('\\', '/'));
        name = name == null ? "" : name.replaceAll("[\\r\\n\"]+", " ").strip();
        return name.isEmpty() ? "file" : name;
    }
}
