package com.library.muras.catalog.repository;

import com.library.muras.catalog.entity.Language;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LanguageRepository extends JpaRepository<Language, String> {
}
