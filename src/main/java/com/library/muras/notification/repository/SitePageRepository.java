package com.library.muras.notification.repository;

import com.library.muras.notification.entity.SitePage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SitePageRepository extends JpaRepository<SitePage, SitePage.Key> {
    List<SitePage> findAllByPage(String page);
}
