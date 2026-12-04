package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.requests.CountrySaveRequest;
import com.library.muras.catalog.dto.response.CountryResponse;
import com.library.muras.catalog.entity.Country;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.ConflictException;
import com.library.muras.catalog.repository.CountryRepository;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.UsageCount;
import com.library.muras.catalog.service.MaterialPurgeService;
import com.library.muras.catalog.service.impl.CountryServiceImpl;
import com.library.muras.catalog.service.impl.CoverImages;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CountryServiceImplTest {

    private static final Map<String, String> AFGHANISTAN =
            Map.of("ky", "Ооганстан", "ru", "Афганистан", "en", "Afghanistan");

    @Mock
    CountryRepository countryRepository;
    @Mock
    MaterialRepository materialRepository;
    @Mock
    CoverImages coverImages;
    @Mock
    MaterialPurgeService purgeService;
    @InjectMocks
    CountryServiceImpl service;

    private static Country country(String code, boolean visible, boolean isDefault) {
        return new Country(UUID.randomUUID(), code, new HashMap<>(AFGHANISTAN), null, null, visible, isDefault);
    }

    @Test
    void searchUsesEscapedPatternAndCounts() {
        Country kgz = country("KGZ", true, true);
        UsageCount<UUID> usage = new UsageCount<>() {
            public UUID getId() { return kgz.getId(); }
            public long getTotal() { return 7; }
        };
        when(countryRepository.search("%50\\%%")).thenReturn(List.of(kgz));
        when(materialRepository.countByCountry()).thenReturn(List.of(usage));

        List<CountryResponse> result = service.search(" 50% ");

        assertThat(result).singleElement().satisfies(r -> {
            assertThat(r.materialsCount()).isEqualTo(7);
            assertThat(r.defaultCountry()).isTrue();
        });
    }

    @Test
    void createIsVisibleByDefault() {
        when(countryRepository.existsByCode("AFG")).thenReturn(false);
        when(countryRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        CountryResponse created = service.create(new CountrySaveRequest("AFG", AFGHANISTAN, null));

        assertThat(created.visible()).isTrue();
        assertThat(created.defaultCountry()).isFalse();
        assertThat(created.names()).isEqualTo(AFGHANISTAN);
    }

    @Test
    void createRejectsDuplicateCode() {
        when(countryRepository.existsByCode("KGZ")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new CountrySaveRequest("KGZ", AFGHANISTAN, null)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void updateRejectsCodeOfAnotherCountry() {
        Country afg = country("AFG", true, false);
        when(countryRepository.findById(afg.getId())).thenReturn(Optional.of(afg));
        when(countryRepository.existsByCodeAndIdNot("KGZ", afg.getId())).thenReturn(true);

        assertThatThrownBy(() -> service.update(afg.getId(), new CountrySaveRequest("KGZ", AFGHANISTAN, null)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void defaultCountryCannotBeHidden() {
        Country kgz = country("KGZ", true, true);
        when(countryRepository.findById(kgz.getId())).thenReturn(Optional.of(kgz));

        assertThatThrownBy(() -> service.setVisible(kgz.getId(), false)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.update(kgz.getId(), new CountrySaveRequest("KGZ", AFGHANISTAN, false)))
                .isInstanceOf(BadRequestException.class);
        assertThat(kgz.isVisible()).isTrue();
    }

    @Test
    void hiddenCountryCannotBecomeDefault() {
        Country afg = country("AFG", false, false);
        when(countryRepository.findById(afg.getId())).thenReturn(Optional.of(afg));

        assertThatThrownBy(() -> service.makeDefault(afg.getId())).isInstanceOf(BadRequestException.class);
        verify(countryRepository, never()).clearDefault();
    }

    @Test
    void makeDefaultClearsPreviousDefault() {
        Country kaz = country("KAZ", true, false);
        when(countryRepository.findById(kaz.getId())).thenReturn(Optional.of(kaz));

        CountryResponse result = service.makeDefault(kaz.getId());

        var order = inOrder(countryRepository);
        order.verify(countryRepository).clearDefault();
        order.verify(countryRepository).save(kaz);
        assertThat(result.defaultCountry()).isTrue();
    }

    @Test
    void defaultCountryCannotBeDeleted() {
        Country kgz = country("KGZ", true, true);
        when(countryRepository.findById(kgz.getId())).thenReturn(Optional.of(kgz));

        assertThatThrownBy(() -> service.delete(kgz.getId(), true)).isInstanceOf(BadRequestException.class);
        verify(countryRepository, never()).delete(any());
    }

    @Test
    void usedCountryCannotBeDeleted() {
        Country kaz = country("KAZ", true, false);
        when(countryRepository.findById(kaz.getId())).thenReturn(Optional.of(kaz));
        when(materialRepository.existsByCountry_IdAndEnabledTrue(kaz.getId())).thenReturn(true);

        assertThatThrownBy(() -> service.delete(kaz.getId(), false)).isInstanceOf(ConflictException.class);
        verify(countryRepository, never()).delete(any());
    }

    @Test
    void unusedCountryIsDeleted() {
        Country afg = country("AFG", true, false);
        afg.setCoverKey("countries/afg/cover.jpg");
        when(countryRepository.findById(afg.getId())).thenReturn(Optional.of(afg));
        UUID deletedMaterial = UUID.randomUUID();
        when(materialRepository.existsByCountry_IdAndEnabledTrue(afg.getId())).thenReturn(false);
        when(materialRepository.findIdsByCountryId(afg.getId())).thenReturn(List.of(deletedMaterial));

        service.delete(afg.getId(), false);

        verify(purgeService).purge(List.of(deletedMaterial));
        verify(countryRepository).delete(afg);
        verify(coverImages).cleanUp(null, "countries/afg/cover.jpg");
    }
}
