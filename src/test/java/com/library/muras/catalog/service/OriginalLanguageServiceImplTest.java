package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.requests.OriginalLanguageCreateRequest;
import com.library.muras.catalog.dto.requests.OriginalLanguageUpdateRequest;
import com.library.muras.catalog.dto.response.OriginalLanguageResponse;
import com.library.muras.catalog.entity.OriginalLanguage;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.ConflictException;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.OriginalLanguageRepository;
import com.library.muras.catalog.service.impl.OriginalLanguageServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OriginalLanguageServiceImplTest {

    @Mock
    OriginalLanguageRepository originalLanguageRepository;
    @Mock
    MaterialRepository materialRepository;
    @InjectMocks
    OriginalLanguageServiceImpl service;

    @Test
    void getAllMarksMainLanguages() {
        when(originalLanguageRepository.findAll(any(Sort.class))).thenReturn(List.of(
                new OriginalLanguage("ky", "Kyrgyz"),
                new OriginalLanguage("fa", "Persian")));

        List<OriginalLanguageResponse> all = service.getAll();

        assertThat(all).containsExactly(
                new OriginalLanguageResponse("ky", "Kyrgyz", true),
                new OriginalLanguageResponse("fa", "Persian", false));
    }

    @Test
    void createAddsNewLanguage() {
        when(originalLanguageRepository.existsById("kk")).thenReturn(false);
        when(originalLanguageRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        OriginalLanguageResponse created = service.create(new OriginalLanguageCreateRequest("kk", " Kazakh "));

        assertThat(created).isEqualTo(new OriginalLanguageResponse("kk", "Kazakh", false));
    }

    @Test
    void createRejectsDuplicate() {
        when(originalLanguageRepository.existsById("kk")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new OriginalLanguageCreateRequest("kk", "Kazakh")))
                .isInstanceOf(ConflictException.class);
        verify(originalLanguageRepository, never()).save(any());
    }

    @Test
    void updateRenames() {
        when(originalLanguageRepository.findById("kk")).thenReturn(Optional.of(new OriginalLanguage("kk", "kk")));
        when(originalLanguageRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        assertThat(service.update("kk", new OriginalLanguageUpdateRequest("Kazakh")).name()).isEqualTo("Kazakh");
    }

    @Test
    void updateUnknownIsNotFound() {
        when(originalLanguageRepository.findById("xx")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update("xx", new OriginalLanguageUpdateRequest("X")))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void deleteMainLanguageIsForbidden() {
        assertThatThrownBy(() -> service.delete("ky")).isInstanceOf(BadRequestException.class);
        verify(originalLanguageRepository, never()).delete(any());
    }

    @Test
    void deleteUsedLanguageIsConflict() {
        when(originalLanguageRepository.findById("fa")).thenReturn(Optional.of(new OriginalLanguage("fa", "Persian")));
        when(materialRepository.existsByOriginalLanguageCode("fa")).thenReturn(true);

        assertThatThrownBy(() -> service.delete("fa")).isInstanceOf(ConflictException.class);
        verify(originalLanguageRepository, never()).delete(any());
    }

    @Test
    void deleteUnusedLanguage() {
        OriginalLanguage fa = new OriginalLanguage("fa", "Persian");
        when(originalLanguageRepository.findById("fa")).thenReturn(Optional.of(fa));
        when(materialRepository.existsByOriginalLanguageCode("fa")).thenReturn(false);

        service.delete("fa");

        verify(originalLanguageRepository).delete(fa);
    }
}
