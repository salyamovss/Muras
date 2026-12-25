package com.library.muras.catalog.entity;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.catalog.enums.TopicRequestStatus;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Table(name = "topic_requests")
public class TopicRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(name = "name", nullable = false, length = 250)
    String name;

    // язык панели, на котором админ написал название
    @Column(name = "language", length = 2)
    String language;

    @Column(name = "comment", columnDefinition = "TEXT")
    String comment;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    TopicRequestStatus status = TopicRequestStatus.NEW;

    @Column(name = "decline_reason", columnDefinition = "TEXT")
    String declineReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "material_id")
    Material material;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requested_by_user_id", nullable = false)
    User requestedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolved_by_user_id")
    User resolvedBy;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    Instant createdAt;

    @Column(name = "resolved_at")
    Instant resolvedAt;
}
