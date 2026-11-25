package com.library.muras.catalog.repository;

import com.library.muras.catalog.entity.Country;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface CountryRepository extends JpaRepository<Country, UUID> {

    @EntityGraph(attributePaths = "names")
    @Query("""
            select c from Country c
            where lower(c.code) like :pattern escape '\\'
               or exists (select 1 from Country x join x.names n
                          where x = c and lower(n) like :pattern escape '\\')
            order by c.code
            """)
    List<Country> search(String pattern);

    @EntityGraph(attributePaths = "names")
    List<Country> findByVisibleTrueOrderByCode();

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, UUID id);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Country c set c.defaultCountry = false where c.defaultCountry = true")
    void clearDefault();
}
