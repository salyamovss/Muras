package com.library.muras.catalog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.Immutable;

import java.util.UUID;

// поисковый индекс материала, заполняется триггерами в базе (см. миграцию 037)
@Entity
@Immutable
@Getter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Table(name = "material_search")
public class MaterialSearch {

    @Id
    @Column(name = "material_id")
    UUID materialId;

    @Column(name = "document", columnDefinition = "tsvector")
    String document;

    @Column(name = "content", columnDefinition = "text")
    String content;
}
