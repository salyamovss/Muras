package com.library.muras.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

import java.time.Instant;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "site_settings")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SiteSetting {

    public static final String SUPPORT_EMAIL = "support.email";
    public static final String SUPPORT_QR = "support.qr";
    public static final String CONTACTS_PHONE = "contacts.phone";
    public static final String CONTACTS_ADDRESS_PREFIX = "contacts.address.";

    @Id
    @Column(name = "key", nullable = false, length = 100)
    String key;

    @Column(name = "value", length = 1000)
    String value;

    @Column(name = "updated_at", nullable = false)
    Instant updatedAt;

    public SiteSetting(String key) {
        this.key = key;
    }
}
