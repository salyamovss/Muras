package com.library.muras.catalog.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.springframework.context.annotation.Configuration;

import java.util.UUID;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Table(name = "material_type_translations", uniqueConstraints = {
        @UniqueConstraint(name = "uk_material_type_language", columnNames = {"material_type_id", "language_code"})})
public class MaterialTypeTranslation {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;
    @ManyToOne
    @JoinColumn(name = "material_type_id", nullable = false)
    MaterialType materialType;
    @ManyToOne
    @JoinColumn(name = "language_code", nullable = false)
    Language language;
    @Column(name = "name", nullable = false)
    String name;
}
