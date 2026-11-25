package com.library.muras.auth.dal.repository;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.dal.enums.Permission;
import com.library.muras.auth.dal.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByUsername(String username);
    Optional<User> findByUsernameIgnoreCase(String username);
    Optional<User> findByEmailIgnoreCase(String email);

    List<User> findAllByOrderByCreatedAtAsc();

    List<User> findAllByRoleAndEnabledTrue(Role role);

    List<User> findAllByEnabledTrueAndIdNot(UUID id);

    long countByRoleAndEnabledTrue(Role role);

    @Query("select count(u) from User u where u.enabled = true and u.role = :role and :permission member of u.permissions")
    long countActiveWithPermission(@Param("role") Role role, @Param("permission") Permission permission);
}
