package com.library.muras.catalog.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Table(name = "material_translations", uniqueConstraints = {
        @UniqueConstraint(name = "uk_material_language", columnNames = {"material_id", "language_code"})})
public class MaterialTranslation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "material_id", nullable = false)
    Material material;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "language_code", nullable = false)
    Language language;

    @Column(name = "title", nullable = false, length = 255)
    String title;

    @Column(name = "description", columnDefinition = "TEXT")
    String description;

    // ключевые слова через запятую, на языке вкладки
    @Column(name = "keywords", length = 500)
    String keywords;

    // автор, которого админ пишет вручную, на языке вкладки
    @Column(name = "author_name", length = 255)
    String authorName;

    // название места, подставляется с карты на языке вкладки
    @Column(name = "place_of_origin", length = 255)
    String placeOfOrigin;

    // источник и правообладатель тоже переводятся, как и остальные поля версии
    @Column(name = "source", length = 250)
    String source;

    @Column(name = "rights_holder", length = 250)
    String rightsHolder;

    @Column(name = "created_at", nullable = false, updatable = false)
    Instant createdAt = Instant.now();

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    Instant updatedAt;
}