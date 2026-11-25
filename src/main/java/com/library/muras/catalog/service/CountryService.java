package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.requests.CountrySaveRequest;
import com.library.muras.catalog.dto.response.CountryResponse;
import com.library.muras.catalog.dto.response.PublicCountryResponse;

import java.util.List;
import java.util.UUID;

public interface CountryService {
    List<CountryResponse> search(String search);
    CountryResponse getById(UUID id);
    CountryResponse create(CountrySaveRequest request);
    CountryResponse update(UUID id, CountrySaveRequest request);
    CountryResponse setVisible(UUID id, boolean visible);
    CountryResponse makeDefault(UUID id);
    void delete(UUID id);
    List<PublicCountryResponse> getVisible();
}
