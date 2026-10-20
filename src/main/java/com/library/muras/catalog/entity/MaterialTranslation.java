package com.library.muras.catalog.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.springframework.context.annotation.Configuration;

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
    @Column(name = "description")
    String description;
    @Column(name  ="created_at", nullable = false)
    Instant createdAt = Instant.now();
}
