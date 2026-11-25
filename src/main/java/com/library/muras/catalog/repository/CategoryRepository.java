package com.library.muras.catalog.repository;

import com.library.muras.catalog.entity.Category;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface CategoryRepository extends JpaRepository<Category, UUID> {

    @EntityGraph(attributePaths = "names")
    @Query("""
            select c from Category c
            where lower(c.slug) like :pattern escape '\\'
               or exists (select 1 from Category x join x.names n
                          where x = c and lower(n) like :pattern escape '\\')
            order by c.slug
            """)
    List<Category> search(String pattern);

    @EntityGraph(attributePaths = "names")
    List<Category> findByVisibleTrueOrderBySlug();

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, UUID id);
}
