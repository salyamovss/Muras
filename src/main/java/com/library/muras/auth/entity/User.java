package com.library.muras.auth.entity;

import com.library.muras.auth.enums.Role;
import com.library.muras.catalog.entity.Material;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.util.ArrayList;
import java.util.List;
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
    @Column(name = "username",unique = true, nullable = false, length = 30)
    String username;
    @Column(name = "email", nullable = false, length = 200)
    String email;
    @Column(name = "crypted_password", nullable = false, length = 250)
    String password;
    @Enumerated(EnumType.STRING)
    @Column(name = "user_role", nullable = false)
    Role role;
    @Column(name = "enabled", nullable = false)
    boolean enabled = true;
    @OneToMany(mappedBy = "createdBy", fetch = FetchType.LAZY)
    private List<Material> materials = new ArrayList<>();
}
