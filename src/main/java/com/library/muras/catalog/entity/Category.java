package com.library.muras.catalog.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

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
    @OneToMany(mappedBy = "category", fetch = FetchType.LAZY)
    private List<CategoryTranslation> translations = new ArrayList<>();
    @ManyToMany(mappedBy = "categories")
    private Set<Material> materials = new HashSet<>();
}
