package com.library.muras.catalog.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Table(name = "countries")
public class Country {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(name = "code", nullable = false, unique = true, length = 3)
    String code;

    @ElementCollection
    @CollectionTable(name = "country_translations", joinColumns = @JoinColumn(name = "country_id"))
    @MapKeyColumn(name = "language_code", length = 2)
    @Column(name = "name", nullable = false, length = 100)
    Map<String, String> names = new HashMap<>();

    @Column(name = "visible", nullable = false)
    boolean visible = true;

    @Column(name = "is_default", nullable = false)
    boolean defaultCountry;
}
