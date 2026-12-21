package com.library.muras.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

import java.io.Serializable;
import java.time.Instant;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "site_pages")
@IdClass(SitePage.Key.class)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SitePage {

    @Id
    @Column(name = "page", nullable = false, length = 30)
    String page;

    @Id
    @Column(name = "language", nullable = false, length = 5)
    String language;

    // JSON с полями SitePageContent
    @Column(name = "content", nullable = false, columnDefinition = "text")
    String content;

    @Column(name = "updated_at", nullable = false)
    Instant updatedAt;

    public SitePage(String page, String language) {
        this.page = page;
        this.language = language;
    }

    public record Key(String page, String language) implements Serializable {
        public Key() {
            this(null, null);
        }
    }
}
