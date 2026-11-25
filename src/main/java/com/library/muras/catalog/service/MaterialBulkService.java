package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.response.BulkSubmitResponse;

import java.util.List;
import java.util.UUID;

public interface MaterialBulkService {

    BulkSubmitResponse submitForReview(List<UUID> materialIds);
}
