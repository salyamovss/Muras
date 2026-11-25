package com.library.muras.catalog.service;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.service.impl.CurrentUserService;
import com.library.muras.catalog.dto.requests.MaterialSaveRequest;
import com.library.muras.catalog.dto.requests.MaterialTranslationInput;
import com.library.muras.catalog.entity.Language;
import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.entity.MaterialTranslation;
import com.library.muras.catalog.entity.MaterialType;
import com.library.muras.catalog.enums.AccessType;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.mapper.MaterialMapper;
import com.library.muras.catalog.mapper.MaterialTranslationMapper;
import com.library.muras.catalog.repository.*;
import com.library.muras.catalog.service.impl.MaterialServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.*;

// язык оригинала при создании материала
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MaterialOriginalLanguageTest {

    @Mock MaterialRepository materialRepository;
    @Mock MaterialTranslationRepository translationRepository;
    @Mock ReviewRequestRepository reviewRequestRepository;
    @Mock MaterialTypeRepository materialTypeRepository;
    @Mock CountryRepository countryRepository;
    @Mock CategoryRepository categoryRepository;
    @Mock LanguageRepository languageRepository;
    @Mock OriginalLanguageRepository originalLanguageRepository;
    @Mock MaterialMapper materialMapper;
    @Mock MaterialTranslationMapper translationMapper;
    @Mock CurrentUserService currentUserService;
    @InjectMocks MaterialServiceImpl service;

    private final UUID typeId = UUID.randomUUID();

    private MaterialSaveRequest request(String originalCode) {
        return new MaterialSaveRequest(typeId, AccessType.values()[0], originalCode,
                "Оригинал", "Описание оригинала", null, null, null, null, null,
                List.of(new MaterialTranslationInput("ru", "Название", null, null, null, null)));
    }

    private void stubSave(MaterialSaveRequest request) {
        Material material = new Material();
        material.setOriginalLanguageCode(request.originalLanguageCode());
        material.setOriginalTitle(request.originalTitle());
        material.setOriginalDescription(request.originalDescription());
        when(currentUserService.getCurrentUser()).thenReturn(new User());
        when(originalLanguageRepository.existsById(request.originalLanguageCode())).thenReturn(true);
        when(materialMapper.toEntity(request)).thenReturn(material);
        when(materialTypeRepository.findById(typeId)).thenReturn(Optional.of(new MaterialType()));
        when(materialRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(languageRepository.findAllById(anyIterable())).thenReturn(List.of(new Language("ru", "Russian")));
        when(translationMapper.toEntity(any())).thenAnswer(inv -> new MaterialTranslation());
        when(translationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private Material savedMaterial() {
        ArgumentCaptor<Material> captor = ArgumentCaptor.forClass(Material.class);
        verify(materialRepository).save(captor.capture());
        return captor.getValue();
    }

    @Test
    void originalLanguageOutsideMainListIsAccepted() {
        // раньше любой язык кроме ky, ru, en давал 404
        MaterialSaveRequest request = request("fa");
        stubSave(request);

        service.createMaterial(request);

        Material saved = savedMaterial();
        assertThat(saved.getOriginalLanguageCode()).isEqualTo("fa");
        assertThat(saved.getOriginalTitle()).isEqualTo("Оригинал");
        assertThat(saved.getOriginalDescription()).isEqualTo("Описание оригинала");
        verify(originalLanguageRepository).existsById("fa");
        verify(languageRepository, never()).existsById(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"ky", "ru", "en"})
    void mainOriginalLanguageDropsSeparateOriginal(String code) {
        MaterialSaveRequest request = request(code);
        stubSave(request);

        service.createMaterial(request);

        Material saved = savedMaterial();
        assertThat(saved.getOriginalTitle()).isNull();
        assertThat(saved.getOriginalDescription()).isNull();
    }

    @Test
    void unknownOriginalLanguageIsNotFound() {
        when(currentUserService.getCurrentUser()).thenReturn(new User());
        when(originalLanguageRepository.existsById("xx")).thenReturn(false);

        assertThatThrownBy(() -> service.createMaterial(request("xx")))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("superadmin");
        verify(materialRepository, never()).save(any());
    }
}
