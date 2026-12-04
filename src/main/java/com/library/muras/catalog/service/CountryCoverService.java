package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.response.CountryResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

// фото страны для главной, списка стран и страницы страны
public interface CountryCoverService {

    CoverImage get(UUID countryId);

    CountryResponse upload(UUID countryId, MultipartFile file);

    CountryResponse delete(UUID countryId);
}
