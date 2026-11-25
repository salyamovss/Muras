package com.library.muras.catalog.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.util.HashMap;
import java.util.Map;

// справочник языков оригинала, его ведёт суперадмин
@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "original_languages")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OriginalLanguage {
    @Id
    @Column(name = "code", nullable = false, length = 30)
    String code;

    @ElementCollection
    @CollectionTable(name = "original_language_translations",
            joinColumns = @JoinColumn(name = "original_language_code"))
    @MapKeyColumn(name = "language_code", length = 2)
    @Column(name = "name", nullable = false, length = 100)
    Map<String, String> names = new HashMap<>();

    @Column(name = "visible", nullable = false)
    boolean visible = true;

    public OriginalLanguage(String code, Map<String, String> names) {
        this.code = code;
        this.names = new HashMap<>(names);
    }
}
