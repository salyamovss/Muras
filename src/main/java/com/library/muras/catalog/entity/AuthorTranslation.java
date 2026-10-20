package com.library.muras.catalog.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.util.UUID;

@Entity
@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Table(name = "author_translations", uniqueConstraints = {
        @UniqueConstraint(name = "uk_author_language", columnNames = {"author_id", "language_code"})
})
public class AuthorTranslation {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id", nullable = false)
    Author author;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "language_code", nullable = false)
    Language language;
    @Column(name = "name", nullable = false, length = 255)
    String name;
    @Column(nullable = true, columnDefinition = "TEXT")
    String biography;
}
