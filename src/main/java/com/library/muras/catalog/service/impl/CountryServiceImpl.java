package com.library.muras.catalog.service.impl;

import com.library.muras.catalog.dto.requests.CountrySaveRequest;
import com.library.muras.catalog.dto.response.CountryResponse;
import com.library.muras.catalog.dto.response.PublicCountryResponse;
import com.library.muras.catalog.entity.Country;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.ConflictException;
import com.library.muras.catalog.exception.ErrorCode;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.repository.CountryRepository;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.UsageCount;
import com.library.muras.catalog.service.MaterialPurgeService;
import com.library.muras.catalog.service.CountryService;
import com.library.muras.common.TextUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CountryServiceImpl implements CountryService {
    private final CountryRepository countryRepository;
    private final MaterialRepository materialRepository;
    private final MaterialPurgeService purgeService;
    private final CoverImages coverImages;

    @Transactional(readOnly = true)
    @Override
    public List<CountryResponse> search(String search) {
        Map<UUID, Long> counts = UsageCount.toMap(materialRepository.countByCountry());
        return countryRepository.search(TextUtils.containsPattern(search)).stream()
                .map(country -> toResponse(country, counts.getOrDefault(country.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    @Override
    public CountryResponse getById(UUID id) {
        return toResponse(find(id));
    }

    @Transactional
    @Override
    public CountryResponse create(CountrySaveRequest request) {
        if (countryRepository.existsByCode(request.code())) {
            throw new ConflictException(ErrorCode.COUNTRY_EXISTS, "Country already exists: " + request.code(),
                    Map.of("code", request.code()));
        }
        Country country = new Country();
        country.setCode(request.code());
        country.setNames(TextUtils.trimValues(request.names()));
        country.setVisible(request.visible() == null || request.visible());
        return toResponse(countryRepository.save(country), 0);
    }

    @Transactional
    @Override
    public CountryResponse update(UUID id, CountrySaveRequest request) {
        Country country = find(id);
        if (countryRepository.existsByCodeAndIdNot(request.code(), id)) {
            throw new ConflictException(ErrorCode.COUNTRY_EXISTS, "Country already exists: " + request.code(),
                    Map.of("code", request.code()));
        }
        country.setCode(request.code());
        country.getNames().clear();
        country.getNames().putAll(TextUtils.trimValues(request.names()));
        if (request.visible() != null) {
            changeVisibility(country, request.visible());
        }
        return toResponse(countryRepository.save(country));
    }

    @Transactional
    @Override
    public CountryResponse setVisible(UUID id, boolean visible) {
        Country country = find(id);
        changeVisibility(country, visible);
        return toResponse(countryRepository.save(country));
    }

    @Transactional
    @Override
    public CountryResponse makeDefault(UUID id) {
        Country country = find(id);
        if (!country.isVisible()) {
            throw new BadRequestException(ErrorCode.HIDDEN_COUNTRY_DEFAULT, "Hidden country cannot be the default one: " + country.getCode());
        }
        if (!country.isDefaultCountry()) {
            countryRepository.clearDefault();
            country = find(id);
            country.setDefaultCountry(true);
            countryRepository.save(country);
        }
        return toResponse(country);
    }

    @Transactional
    @Override
    public void delete(UUID id, boolean withMaterials) {
        Country country = find(id);
        if (country.isDefaultCountry()) {
            throw new BadRequestException(ErrorCode.DEFAULT_COUNTRY_DELETE,
                    "Default country cannot be deleted, choose another default first");
        }
        if (!withMaterials && materialRepository.existsByCountry_IdAndEnabledTrue(id)) {
            throw new ConflictException(ErrorCode.COUNTRY_IN_USE, "Country is in use: " + country.getCode(),
                    Map.of("code", country.getCode()));
        }
        // удалённые в корзину материалы держат ссылку на страну, их убираем вместе с ней
        purgeService.purge(materialRepository.findIdsByCountryId(id));
        countryRepository.delete(country);
        coverImages.cleanUp(null, country.getCoverKey());
    }

    @Transactional(readOnly = true)
    @Override
    public List<PublicCountryResponse> getVisible() {
        return countryRepository.findByVisibleTrueOrderByCode().stream()
                .map(c -> new PublicCountryResponse(c.getId(), c.getCode(), Map.copyOf(c.getNames()),
                        c.isDefaultCountry(), coverVersion(c)))
                .toList();
    }

    private void changeVisibility(Country country, boolean visible) {
        if (!visible && country.isDefaultCountry()) {
            throw new BadRequestException(ErrorCode.DEFAULT_COUNTRY_HIDE,
                    "Default country cannot be hidden, choose another default first");
        }
        country.setVisible(visible);
    }

    private static Long coverVersion(Country country) {
        return country.getCoverKey() == null || country.getCoverUpdatedAt() == null
                ? null : country.getCoverUpdatedAt().toEpochMilli();
    }

    private Country find(UUID id) {
        return countryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Country not found: " + id));
    }

    private CountryResponse toResponse(Country country) {
        return toResponse(country, materialRepository.countByCountry_IdAndEnabledTrue(country.getId()));
    }

    private CountryResponse toResponse(Country country, long materialsCount) {
        return new CountryResponse(country.getId(), country.getCode(), Map.copyOf(country.getNames()),
                coverVersion(country), country.isVisible(), country.isDefaultCountry(), materialsCount);
    }
}
