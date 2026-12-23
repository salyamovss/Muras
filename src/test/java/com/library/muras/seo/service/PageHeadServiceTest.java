package com.library.muras.seo.service;

import com.library.muras.catalog.dto.response.PublicCountryResponse;
import com.library.muras.catalog.dto.response.PublicMaterialResponse;
import com.library.muras.catalog.dto.response.PublicTranslationResponse;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.service.CountryService;
import com.library.muras.catalog.service.MaterialQueryService;
import com.library.muras.notification.dto.SitePageContent;
import com.library.muras.notification.dto.SitePageTexts;
import com.library.muras.notification.service.SitePageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PageHeadServiceTest {

    private static final String SITE = "https://site.org";

    private final MaterialQueryService materials = mock(MaterialQueryService.class);
    private final CountryService countries = mock(CountryService.class);
    private final SitePageService sitePages = mock(SitePageService.class);
    private PageHeadService service;

    @BeforeEach
    void setUp() throws IOException {
        service = new PageHeadService(materials, countries, sitePages, new PageTexts());
    }

    @Test
    void materialHasOwnTitleInRequestedLanguage() {
        when(materials.getPublicMaterialBySlug("oramal")).thenReturn(material(
                translation("ru", "Кестели орамал", "Головной убор"),
                translation("en", "Kesteli Oramal", "A headdress")));

        String head = service.render("/materials/oramal?lang=en", SITE);

        assertThat(head)
                .contains("<title>Kesteli Oramal | Aigine Heritage</title>")
                .contains("content=\"A headdress\"")
                .contains("hreflang=\"ru\" href=\"https://site.org/materials/oramal?lang=ru\"")
                .contains("hreflang=\"x-default\" href=\"https://site.org/materials/oramal\"")
                .doesNotContain("hreflang=\"ky\"")
                .doesNotContain("noindex");
    }

    @Test
    void missingTranslationFallsBackToRussian() {
        when(materials.getPublicMaterialBySlug("oramal")).thenReturn(material(
                translation("en", "Kesteli Oramal", null), translation("ru", "Кестели орамал", null)));

        String head = service.render("/materials/oramal/?lang=ky", SITE);

        assertThat(head)
                .contains("<title>Кестели орамал | Aigine Heritage</title>")
                .contains("content=\"Автор, Нарын, 1950\"");
    }

    @Test
    void textIsEscapedAndShortened() {
        when(materials.getPublicMaterialBySlug("x")).thenReturn(material(
                translation("ru", "</title><script>\"А\" & Б", "слово\n\n".repeat(100))));

        String head = service.render("/materials/x", SITE);

        assertThat(head).contains("<title>&lt;/title&gt;&lt;script&gt;&quot;А&quot; &amp; Б | Aigine Heritage</title>");
        assertThat(head).doesNotContain("<script>");
        String description = head.substring(head.indexOf("content=\"") + 9, head.indexOf("\" />"));
        assertThat(description).startsWith("слово слово").endsWith("слово…").hasSizeLessThanOrEqualTo(201);
    }

    @Test
    void unknownPagesAreNotIndexed() {
        when(materials.getPublicMaterialBySlug("gone")).thenThrow(new NotFoundException("Material Not Found"));

        for (String uri : List.of("/materials/gone", "/materials/a/b", "/countries/xyz", "/nothing",
                "/materials/%zz", "country", "http://[")) {
            assertThat(service.render(uri, SITE)).as(uri)
                    .contains("noindex").contains("Страница не найдена").doesNotContain("hreflang");
        }
    }

    @Test
    void adminPanelIsNotIndexed() {
        assertThat(service.render("/admin/users", SITE))
                .contains("<title>Aigine Heritage</title>").contains("noindex");
    }

    @Test
    void homePageKeepsSiteName() {
        assertThat(service.render("/", SITE))
                .contains("<title>Aigine Heritage</title>")
                .contains("Айгине")
                .contains("href=\"https://site.org/?lang=ky\"");
    }

    @Test
    void savedPageTextWins() {
        when(sitePages.get("about")).thenReturn(new SitePageTexts(null,
                new SitePageContent("О фонде", null, List.of(), Map.of()), null));

        assertThat(service.render("/about", SITE)).contains("<title>О фонде | ").contains("цифровая библиотека");
        assertThat(service.render("/about?lang=en", SITE)).contains("<title>About us | ");
    }

    @Test
    void countryAndAuthor() {
        when(countries.getVisible()).thenReturn(List.of(new PublicCountryResponse(UUID.randomUUID(), "KGZ",
                Map.of("ru", "Кыргызстан", "en", "Kyrgyzstan"), true, null)));

        assertThat(service.render("/countries/kgz?lang=en", SITE)).contains("<title>Kyrgyzstan | ");
        assertThat(service.render("/authors/%D0%90%D0%B9%20%D0%91", SITE))
                .contains("<title>Ай Б | ").doesNotContain("hreflang");
    }

    private static PublicTranslationResponse translation(String language, String title, String description) {
        return new PublicTranslationResponse(language, title, description, null, "Автор", "Нарын", null, null);
    }

    private static PublicMaterialResponse material(PublicTranslationResponse... translations) {
        return new PublicMaterialResponse(UUID.randomUUID(), "slug", "PDF", null, null, "1950", null, null, null,
                "ru", null, null, null, List.of(translations), List.of(), null);
    }
}
