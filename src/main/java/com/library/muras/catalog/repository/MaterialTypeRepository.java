package com.library.muras.catalog.repository;

import com.library.muras.catalog.entity.MaterialType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface MaterialTypeRepository extends JpaRepository<MaterialType, UUID> {

    Optional<MaterialType> findByCode(String code);
}
