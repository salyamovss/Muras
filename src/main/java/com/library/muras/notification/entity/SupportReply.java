package com.library.muras.notification.entity;

import com.library.muras.auth.dal.entity.User;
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
@Table(name = "support_replies")
public class SupportReply {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "support_request_id", nullable = false)
    SupportRequest request;

    @Column(name = "subject", nullable = false, length = 200)
    String subject;

    @Column(name = "text", nullable = false, columnDefinition = "TEXT")
    String text;

    @Column(name = "attachment_names", columnDefinition = "TEXT")
    String attachmentNames;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sent_by_user_id")
    User sentBy;

    @CreationTimestamp
    @Column(name = "sent_at", nullable = false, updatable = false)
    Instant sentAt;
}
