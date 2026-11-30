package com.library.muras.auth.dal.repository;

import com.library.muras.auth.dal.entity.PermissionTemplate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PermissionTemplateRepository extends JpaRepository<PermissionTemplate, UUID> {

    List<PermissionTemplate> findAllByOrderByNameAsc();

    Optional<PermissionTemplate> findByNameIgnoreCase(String name);
}
