package com.library.muras.auth.dal.entity;

import com.library.muras.auth.dal.enums.Permission;
import com.library.muras.auth.dal.enums.Role;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(name = "username", unique = true, nullable = false, length = 30)
    String username;

    @Column(name = "full_name", length = 100)
    String fullName;

    @Column(name = "email")
    String email;

    @Column(name = "crypted_password", nullable = false, length = 250)
    String password;

    @Enumerated(EnumType.STRING)
    @Column(name = "user_role", nullable = false)
    Role role;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_permissions", joinColumns = @JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "permission", nullable = false, length = 40)
    Set<Permission> permissions = EnumSet.noneOf(Permission.class);

    @Column(name = "enabled", nullable = false)
    boolean enabled = true;

    @Column(name = "failed_attempts", nullable = false)
    int failedAttempts = 0;

    @Column(name = "locked_until")
    Instant lockedUntil;

    @Column(name = "created_at", nullable = false, updatable = false)
    Instant createdAt;

    @Column(name = "created_by")
    UUID createdBy;

    public String displayName() {
        return fullName != null ? fullName : username;
    }

    public boolean hasPermission(Permission permission) {
        return permissions.contains(permission);
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}