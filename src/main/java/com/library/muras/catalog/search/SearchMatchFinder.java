package com.library.muras.catalog.search;

import com.library.muras.catalog.dto.response.SearchMatch;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Array;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class SearchMatchFinder {

    private final NamedParameterJdbcTemplate jdbc;

    public Map<UUID, SearchMatch> find(Collection<UUID> materialIds, String search, String lang) {
        SearchQuery query = SearchQuery.parse(search);
        Map<UUID, SearchMatch> matches = new HashMap<>();
        if (query.isEmpty() || materialIds.isEmpty()) {
            return matches;
        }
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("ids", materialIds)
                .addValue("words", (query.text() + " " + query.transliterated().text()).trim())
                .addValue("lang", lang);
        jdbc.query("""
                SELECT id, hits,
                       CASE WHEN 'description' = ANY(hits) THEN material_search_snippet(id, :lang, :words) END AS snippet
                FROM (SELECT m.id, material_search_hits(m.id, :words) AS hits
                      FROM materials m WHERE m.id IN (:ids)) found
                """, params, rs -> {
            matches.put(rs.getObject("id", UUID.class),
                    new SearchMatch(toList(rs.getArray("hits")), rs.getString("snippet")));
        });
        return matches;
    }

    private static List<String> toList(Array array) throws SQLException {
        return array == null ? List.of() : Arrays.asList((String[]) array.getArray());
    }
}
