package com.library.muras.catalog.repository;

import com.library.muras.catalog.entity.OriginalLanguage;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface OriginalLanguageRepository extends JpaRepository<OriginalLanguage, String> {

    @EntityGraph(attributePaths = "names")
    @Query("""
            select l from OriginalLanguage l
            where lower(l.code) like :pattern escape '\\'
               or exists (select 1 from OriginalLanguage x join x.names n
                          where x = l and lower(n) like :pattern escape '\\')
            order by l.code
            """)
    List<OriginalLanguage> search(String pattern);

    @EntityGraph(attributePaths = "names")
    List<OriginalLanguage> findByVisibleTrueOrderByCode();
}
