package com.library.muras.seo.service;

import com.library.muras.catalog.enums.MaterialStatus;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.PublishedPage;
import com.library.muras.catalog.service.CountryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

import java.time.Instant;
import java.util.List;

// Карта сайта: все страницы, которые стоит показать поисковику
@Service
@RequiredArgsConstructor
public class SitemapService {

    // в одном файле карты сайта может быть не больше 50 000 адресов
    private static final int MAX_MATERIAL_PAGES = 24_000;

    private final MaterialRepository materialRepository;
    private final CountryService countryService;
    private final PageTexts texts;

    @Transactional(readOnly = true)
    public String render(String baseUrl) {
        StringBuilder xml = new StringBuilder("""
                <?xml version="1.0" encoding="UTF-8"?>
                <urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
                """);
        texts.paths().forEach(path -> allLanguages(xml, baseUrl + path));
        countryService.getVisible().forEach(country ->
                allLanguages(xml, baseUrl + "/countries/" + country.code().toLowerCase()));

        List<PublishedPage> materials = materialRepository.findPublishedPages(
                List.of(MaterialStatus.PUBLISHED, MaterialStatus.DELETE_REQUESTED), Limit.of(MAX_MATERIAL_PAGES));
        String previous = null;
        for (PublishedPage material : materials) {
            String page = baseUrl + "/materials/" + material.getSlug();
            if (!page.equals(previous)) {
                url(xml, page, material.getUpdatedAt());
                previous = page;
            }
            if (material.getLanguage() != null) {
                url(xml, page + "?lang=" + material.getLanguage(), material.getUpdatedAt());
            }
        }
        return xml.append("</urlset>\n").toString();
    }

    private static void allLanguages(StringBuilder xml, String page) {
        url(xml, page, null);
        PageHeadService.LANGUAGES.forEach(code -> url(xml, page + "?lang=" + code, null));
    }

    private static void url(StringBuilder xml, String address, Instant updatedAt) {
        xml.append("<url><loc>").append(HtmlUtils.htmlEscape(address, "UTF-8")).append("</loc>");
        if (updatedAt != null) {
            xml.append("<lastmod>").append(updatedAt).append("</lastmod>");
        }
        xml.append("</url>\n");
    }
}
