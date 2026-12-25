package com.library.muras.catalog.entity;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.catalog.enums.AccessType;
import com.library.muras.catalog.enums.MaterialStatus;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Table(name = "materials")
public class Material {

    private static final List<String> TITLE_LANGUAGES = List.of("ru", "ky", "en");

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(name = "slug", unique = true, length = 250)
    String slug;

    // ставится по формату основного файла, у черновика без файла пусто
    @ManyToOne
    @JoinColumn(name = "material_type_id")
    MaterialType materialType;

    @Enumerated(EnumType.STRING)
    @Column(name = "access_type", nullable = false, length = 30)
    AccessType accessType;

    // обязательность страны, источника, правообладателя и периода
    // проверяется при отправке на проверку, а не при сохранении черновика
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "country_id")
    Country country;

    // свободный текст: "1150", "1000-1200", "XI век"
    @Column(name = "year_or_period", length = 100)
    String yearOrPeriod;

    // точка на карте для места происхождения, название места хранится в переводах
    @Column(name = "place_latitude")
    Double placeLatitude;

    @Column(name = "place_longitude")
    Double placeLongitude;

    @Column(name = "original_language_code", nullable = false, length = 30)
    String originalLanguageCode;

    // заполняются только если язык оригинала не ky, ru, en
    @Column(name = "original_title", length = 255)
    String originalTitle;

    @Column(name = "original_description", columnDefinition = "TEXT")
    String originalDescription;

    @Column(name = "original_keywords", length = 500)
    String originalKeywords;

    @Column(name = "original_author_name", length = 255)
    String originalAuthorName;

    @Column(name = "original_place_of_origin", length = 255)
    String originalPlaceOfOrigin;

    @Column(name = "original_source", length = 250)
    String originalSource;

    @Column(name = "original_rights_holder", length = 250)
    String originalRightsHolder;

    @Enumerated(EnumType.STRING)
    @Column(name = "material_status", nullable = false, length = 30)
    MaterialStatus materialStatus = MaterialStatus.DRAFT;

    @Column(name = "published_at")
    Instant publishedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    Instant createdAt = Instant.now();

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    Instant updatedAt;

    // мягкое удаление: false = материал удалён
    @Column(name = "enabled", nullable = false)
    boolean enabled = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_user_id")
    User createdBy;

    @ManyToMany
    @JoinTable(
            name = "material_categories",
            joinColumns = @JoinColumn(name = "material_id"),
            inverseJoinColumns = @JoinColumn(name = "category_id")
    )
    Set<Category> categories = new HashSet<>();

    @OneToMany(mappedBy = "material", fetch = FetchType.LAZY)
    List<MaterialFile> files = new ArrayList<>();

    @OneToMany(mappedBy = "material", fetch = FetchType.LAZY)
    List<MaterialTranslation> translations = new ArrayList<>();

    // название для уведомлений и списков панели, у пустого черновика его может не быть
    public String displayTitle() {
        return translations.stream()
                .filter(t -> TITLE_LANGUAGES.contains(t.getLanguage().getCode()))
                .min(Comparator.comparing(t -> TITLE_LANGUAGES.indexOf(t.getLanguage().getCode())))
                .map(MaterialTranslation::getTitle)
                .orElse(originalTitle);
    }
}
