package com.library.muras.catalog.service.impl;

import com.library.muras.catalog.dto.response.CountryResponse;
import com.library.muras.catalog.entity.Country;
import com.library.muras.catalog.exception.ErrorCode;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.repository.CountryRepository;
import com.library.muras.catalog.service.CountryCoverService;
import com.library.muras.catalog.service.CountryService;
import com.library.muras.catalog.service.CoverImage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CountryCoverServiceImpl implements CountryCoverService {

    private final CountryRepository countryRepository;
    private final CountryService countryService;
    private final CoverImages coverImages;

    @Override
    @Transactional(readOnly = true)
    public CoverImage get(UUID countryId) {
        Country country = find(countryId);
        if (country.getCoverKey() == null || !country.isVisible()) {
            throw new NotFoundException(ErrorCode.PHOTO_NOT_FOUND, "Country has no photo");
        }
        return coverImages.read(country.getCoverKey());
    }

    @Override
    @Transactional
    public CountryResponse upload(UUID countryId, MultipartFile file) {
        Country country = find(countryId);
        String key = coverImages.store("countries/" + country.getId(), file);
        return replace(country, key);
    }

    @Override
    @Transactional
    public CountryResponse delete(UUID countryId) {
        return replace(find(countryId), null);
    }

    private CountryResponse replace(Country country, String key) {
        String old = country.getCoverKey();
        country.setCoverKey(key);
        country.setCoverUpdatedAt(Instant.now());
        countryRepository.save(country);
        coverImages.cleanUp(key, old);
        return countryService.getById(country.getId());
    }

    private Country find(UUID id) {
        return countryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.COUNTRY_NOT_FOUND, "Country not found: " + id));
    }
}
