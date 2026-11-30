package com.library.muras.catalog.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;
import java.util.*;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Table(name = "categories")
public class Category {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(name = "slug", nullable = false, unique = true, length = 250)
    String slug;

    @ElementCollection
    @CollectionTable(name = "category_translations", joinColumns = @JoinColumn(name = "category_id"))
    @MapKeyColumn(name = "language_code", length = 2)
    @Column(name = "name", nullable = false, length = 250)
    Map<String, String> names = new HashMap<>();

    // короткое описание темы для карусели на главной, на языках сайта
    @ElementCollection
    @CollectionTable(name = "category_descriptions", joinColumns = @JoinColumn(name = "category_id"))
    @MapKeyColumn(name = "language_code", length = 2)
    @Column(name = "description", nullable = false, length = 300)
    Map<String, String> descriptions = new HashMap<>();

    // ключ обложки в хранилище файлов
    @Column(name = "cover_key", length = 300)
    String coverKey;

    @Column(name = "cover_updated_at")
    Instant coverUpdatedAt;

    @Column(name = "visible", nullable = false)
    boolean visible = true;

    @ManyToMany(mappedBy = "categories")
    Set<Material> materials = new HashSet<>();
}
