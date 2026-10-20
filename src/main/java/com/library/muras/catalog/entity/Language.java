package com.library.muras.catalog.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Table(name  ="languages")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Language {
    @Id
    @Column(name ="code", nullable = false, length = 2)
    String code;
    @Column(name ="name", nullable = false, length = 100)
    String name;
}
