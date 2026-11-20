package com.library.muras.auth.dal.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Table(name = "refresh_token_tb")
public class RefreshToken {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "users_id", nullable = false)
    User user;
    @Column(name = "token_hash", nullable = false, unique = true)
    String tokenHash;
    @Column(nullable = false)
    Instant expiresAt;
    @Column(nullable = false)
    boolean revoked = false;
    @Column(nullable = false)
    Instant createdAt = Instant.now();
}
