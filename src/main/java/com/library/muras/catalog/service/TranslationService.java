package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.requests.TranslateRequest;
import com.library.muras.catalog.dto.response.TranslateResponse;

public interface TranslationService {

    boolean isEnabled();

    TranslateResponse translate(TranslateRequest request);
}
