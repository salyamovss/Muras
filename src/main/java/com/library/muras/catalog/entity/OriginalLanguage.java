package com.library.muras.catalog.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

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
    @Column(name = "name", nullable = false, length = 100)
    String name;
}
