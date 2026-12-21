package com.library.muras.notification.service;

import com.library.muras.notification.dto.request.SiteContactsRequest;
import com.library.muras.notification.dto.response.SiteContactsResponse;

public interface SiteContactsService {
    SiteContactsResponse get();

    SiteContactsResponse update(SiteContactsRequest request);
}
