package com.library.muras.seo.service;

import com.library.muras.catalog.dto.response.PublicCountryResponse;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.PublishedPage;
import com.library.muras.catalog.service.CountryService;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SitemapServiceTest {

    private final MaterialRepository materials = mock(MaterialRepository.class);
    private final CountryService countries = mock(CountryService.class);

    @Test
    void listsPagesCountriesAndMaterialsInTheirLanguages() throws IOException {
        when(countries.getVisible()).thenReturn(List.of(
                new PublicCountryResponse(UUID.randomUUID(), "KGZ", Map.of(), true, null)));
        when(materials.findPublishedPages(any(), any())).thenReturn(List.of(
                page("oramal", "ru"), page("oramal", "en"), page("untranslated", null)));

        String xml = new SitemapService(materials, countries, new PageTexts()).render("https://site.org");

        assertThat(xml)
                .contains("<loc>https://site.org/about?lang=ky</loc>")
                .contains("<loc>https://site.org/countries/kgz</loc>")
                .contains("<loc>https://site.org/materials/oramal?lang=en</loc><lastmod>2026-12-01T00:00:00Z</lastmod>")
                .contains("<loc>https://site.org/materials/untranslated</loc>")
                .doesNotContain("oramal?lang=ky")
                .doesNotContain("untranslated?lang")
                .doesNotContain("notFound");
        assertThat(xml).containsOnlyOnce("<loc>https://site.org/materials/oramal</loc>");
    }

    private static PublishedPage page(String slug, String language) {
        return new PublishedPage() {
            @Override
            public String getSlug() {
                return slug;
            }

            @Override
            public String getLanguage() {
                return language;
            }

            @Override
            public Instant getUpdatedAt() {
                return Instant.parse("2026-12-01T00:00:00Z");
            }
        };
    }
}
