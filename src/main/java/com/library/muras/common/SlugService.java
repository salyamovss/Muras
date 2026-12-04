package com.library.muras.common;

import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.ErrorCode;
import com.library.muras.catalog.repository.MaterialRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class SlugService {

    // колонка slug: 250 символов, запас на суффикс "-123"
    private static final int MAX_BASE_LENGTH = 240;

    private final MaterialRepository materialRepository;

    public String generateUniqueSlug(String title) {
        if (title == null || title.isBlank()) {
            throw new BadRequestException(ErrorCode.ENGLISH_TITLE_REQUIRED, "English title is required to create a slug");
        }

        String baseSlug = title
                .trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");

        if (baseSlug.isBlank()) {
            throw new BadRequestException(ErrorCode.ENGLISH_TITLE_NOT_LATIN, "English title must contain latin letters or digits");
        }

        if (baseSlug.length() > MAX_BASE_LENGTH) {
            baseSlug = baseSlug.substring(0, MAX_BASE_LENGTH).replaceAll("-$", "");
        }

        String slug = baseSlug;
        int counter = 2;

        while (materialRepository.existsBySlug(slug)) {
            slug = baseSlug + "-" + counter;
            counter++;
        }

        return slug;
    }
}