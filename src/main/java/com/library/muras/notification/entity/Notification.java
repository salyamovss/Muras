package com.library.muras.notification.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Table(name = "notifications")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @Column(name = "user_id", nullable = false)
    UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 40)
    NotificationType type;

    @Column(name = "material_id")
    UUID materialId;

    // название и имя сохраняются на момент события, чтобы уведомление читалось и после удаления материала
    @Column(name = "material_title", length = 300)
    String materialTitle;

    @Column(name = "topic_name", length = 250)
    String topicName;

    @Column(name = "actor_name", length = 200)
    String actorName;

    @Column(name = "comment", columnDefinition = "TEXT")
    String comment;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    Instant createdAt;

    @Column(name = "read_at")
    Instant readAt;
}
