package com.library.muras.catalog.entity;

import com.library.muras.catalog.enums.FileRole;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.Instant;
import java.util.UUID;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Table(name = "material_files")
public class MaterialFile {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    UUID id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "material_id", nullable = false)
    Material material;
    @Column(name = "storage_key", nullable = false, unique = true, length = 500)
    String storageKey;
    @Column(name = "original_file_name", nullable = false, length = 255)
    String originalFileName;
    @Column(name = "content_type", nullable = false, length = 150)
    String contentType;
    @Column(name = "size_bytes", nullable = false)
    Long sizeBytes;
//    назначение файла
    @Enumerated(EnumType.STRING)
    @Column(name = "file_role", nullable = false)
    FileRole fileRole;
    @Column(name = "created_at", nullable = false)
    Instant createdAt = Instant.now();
}
