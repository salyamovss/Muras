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

    @ElementCollection
    @CollectionTable(name = "category_translations", joinColumns = @JoinColumn(name = "category_id"))
    @MapKeyColumn(name = "language_code", length = 2)
    @Column(name = "name", nullable = false, length = 250)
    Map<String, String> names = new HashMap<>();

    @Column(name = "visible", nullable = false)
    boolean visible = true;

    @ManyToMany(mappedBy = "categories")
    Set<Material> materials = new HashSet<>();
}
