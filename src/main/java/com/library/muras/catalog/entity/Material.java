package com.library.muras.catalog.entity;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.catalog.enums.AccessType;
import com.library.muras.catalog.enums.MaterialStatus;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;


import java.time.Instant;
import java.util.*;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Table(name = "materials")
public class  Material {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;
    @Column(name = "slug", unique = true, length = 250)
    String slug;
    @ManyToOne
    @JoinColumn(name = "material_type_id", nullable = false)
    MaterialType materialType;
    @Enumerated(EnumType.STRING)
    @Column(name = "access_type", nullable = false, length = 30)
    AccessType accessType;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "country_id")
    Country country;
    @Column(name = "source", nullable = true, length = 250)
    String source;
    @Column(name = "rights_holder", nullable = true, length = 250)
    String rightsHolder;
    @Column(name = "year")
    Integer year;
    @OneToMany(mappedBy = "material", fetch = FetchType.LAZY)
    List<MaterialFile> files = new ArrayList<>();
    @Column(name = "original_language_code", nullable = false, length = 30)
    String originalLanguageCode;
    @Column(name = "original_title", nullable = false, length = 255)
    String originalTitle;
    @Column(name = "original_description", nullable = false, columnDefinition = "TEXT")
    String originalDescription;;
    @Enumerated(EnumType.STRING)
    @Column(name  = "material_status", nullable = false)
    MaterialStatus materialStatus = MaterialStatus.DRAFT;
    @Column(name  ="published_at")
    Instant publishedAt;
    @Column(name = "created_at", nullable = false)
    Instant createdAt = Instant.now();
    @ManyToMany
    @JoinTable(
            name = "material_categories",
            joinColumns = @JoinColumn(name = "material_id"),
            inverseJoinColumns = @JoinColumn(name = "category_id")
    )
    Set<Category> categories = new HashSet<>();
    @ManyToMany
    @JoinTable(name = "material_authors", joinColumns = @JoinColumn(name = "material_id"),
            inverseJoinColumns = @JoinColumn(name = "author_id"))
    Set<Author> authors =  new HashSet<>();
    @OneToMany(mappedBy = "material", fetch = FetchType.LAZY)
    private List<MaterialTranslation> translations = new ArrayList<>();
    @Column(name = "enabled", nullable = false)
    boolean enabled = true;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_user_id")
    private User createdBy;
}
