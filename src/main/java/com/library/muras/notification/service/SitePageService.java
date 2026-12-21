package com.library.muras.notification.service;

import com.library.muras.notification.dto.SitePageTexts;

public interface SitePageService {
    SitePageTexts get(String page);

    SitePageTexts update(String page, SitePageTexts texts);
}
