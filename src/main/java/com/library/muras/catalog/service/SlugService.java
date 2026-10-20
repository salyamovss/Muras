
package com.library.muras.catalog.service;

import com.library.muras.catalog.repository.MaterialRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class SlugService {

    private final MaterialRepository materialRepository;

    public String generateUniqueSlug(String title) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                    "Title cannot be null or blank"
            );
        }

        String baseSlug = title
                .trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");

        if (baseSlug.isBlank()) {
            throw new IllegalArgumentException(
                    "Title must contain English letters or digits"
            );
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
