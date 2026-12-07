package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.requests.OriginalLanguageCreateRequest;
import com.library.muras.catalog.dto.requests.OriginalLanguageUpdateRequest;
import com.library.muras.catalog.dto.response.OriginalLanguageResponse;
import com.library.muras.catalog.dto.response.PublicReferenceResponse;
import com.library.muras.catalog.entity.OriginalLanguage;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.ConflictException;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.OriginalLanguageRepository;
import com.library.muras.catalog.repository.UsageCount;
import com.library.muras.catalog.service.impl.OriginalLanguageServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OriginalLanguageServiceImplTest {

    private static final Map<String, String> KAZAKH = Map.of("ky", "Казак тили", "ru", "Казахский", "en", "Kazakh");

    @Mock
    OriginalLanguageRepository originalLanguageRepository;
    @Mock
    MaterialRepository materialRepository;
    @InjectMocks
    OriginalLanguageServiceImpl service;

    private static UsageCount<String> count(String code, long total) {
        return new UsageCount<>() {
            public String getId() { return code; }
            public long getTotal() { return total; }
        };
    }

    @Test
    void searchMarksMainLanguagesAndCountsMaterials() {
        when(originalLanguageRepository.search("%pe%")).thenReturn(List.of(
                new OriginalLanguage("ky", Map.of("en", "Kyrgyz")),
                new OriginalLanguage("fa", Map.of("en", "Persian"))));
        when(materialRepository.countByOriginalLanguage()).thenReturn(List.of(count("fa", 5)));

        List<OriginalLanguageResponse> all = service.search("Pe");

        assertThat(all).extracting(OriginalLanguageResponse::code, OriginalLanguageResponse::main,
                        OriginalLanguageResponse::materialsCount)
                .containsExactly(tuple("ky", true, 0L), tuple("fa", false, 5L));
    }

    @Test
    void createTrimsNames() {
        when(originalLanguageRepository.existsById("kk")).thenReturn(false);
        when(originalLanguageRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        OriginalLanguageResponse created = service.create(new OriginalLanguageCreateRequest("kk",
                Map.of("ky", " Казак тили ", "ru", "Казахский", "en", "Kazakh "), null));

        assertThat(created.names()).isEqualTo(KAZAKH);
        assertThat(created.visible()).isTrue();
    }

    @Test
    void createRejectsDuplicate() {
        when(originalLanguageRepository.existsById("kk")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new OriginalLanguageCreateRequest("kk", KAZAKH, null)))
                .isInstanceOf(ConflictException.class);
        verify(originalLanguageRepository, never()).save(any());
    }

    @Test
    void updateReplacesNamesAndKeepsVisibilityWhenNotGiven() {
        OriginalLanguage language = new OriginalLanguage("kk", Map.of("en", "kk", "ky", "kk", "ru", "kk"));
        language.setVisible(false);
        when(originalLanguageRepository.findById("kk")).thenReturn(Optional.of(language));
        when(originalLanguageRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        OriginalLanguageResponse updated = service.update("kk", new OriginalLanguageUpdateRequest(KAZAKH, null, null));

        assertThat(updated.names()).isEqualTo(KAZAKH);
        assertThat(updated.visible()).isFalse();
    }

    @Test
    void wrongCodeIsChangedAndMaterialsMoveToTheNewOne() {
        OriginalLanguage wrong = new OriginalLanguage("kz", KAZAKH);
        when(originalLanguageRepository.findById("kz")).thenReturn(Optional.of(wrong));
        when(originalLanguageRepository.existsById("kk")).thenReturn(false);
        when(originalLanguageRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        OriginalLanguageResponse updated = service.update("kz", new OriginalLanguageUpdateRequest(KAZAKH, null, "kk"));

        assertThat(updated.code()).isEqualTo("kk");
        assertThat(updated.names()).isEqualTo(KAZAKH);
        var order = inOrder(originalLanguageRepository, materialRepository);
        order.verify(originalLanguageRepository).saveAndFlush(any());
        order.verify(materialRepository).changeOriginalLanguageCode("kz", "kk");
        order.verify(originalLanguageRepository).delete(wrong);
    }

    @Test
    void codeCannotBecomeAMainLanguage() {
        when(originalLanguageRepository.findById("kz")).thenReturn(Optional.of(new OriginalLanguage("kz", KAZAKH)));

        assertThatThrownBy(() -> service.update("kz", new OriginalLanguageUpdateRequest(KAZAKH, null, "ru")))
                .isInstanceOf(BadRequestException.class);
        verify(materialRepository, never()).changeOriginalLanguageCode(any(), any());
    }

    @Test
    void updateUnknownIsNotFound() {
        when(originalLanguageRepository.findById("xx")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update("xx", new OriginalLanguageUpdateRequest(KAZAKH, null, null)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void setVisibleHidesLanguage() {
        when(originalLanguageRepository.findById("kk")).thenReturn(Optional.of(new OriginalLanguage("kk", KAZAKH)));
        when(originalLanguageRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        assertThat(service.setVisible("kk", false).visible()).isFalse();
    }

    @Test
    void publicListContainsOnlyVisible() {
        when(originalLanguageRepository.findByVisibleTrueOrderByCode())
                .thenReturn(List.of(new OriginalLanguage("kk", KAZAKH)));

        assertThat(service.getVisible()).containsExactly(new PublicReferenceResponse("kk", KAZAKH));
    }

    @Test
    void deleteMainLanguageIsForbidden() {
        assertThatThrownBy(() -> service.delete("ky")).isInstanceOf(BadRequestException.class);
        verify(originalLanguageRepository, never()).delete(any());
    }

    @Test
    void deleteUsedLanguageIsConflict() {
        when(originalLanguageRepository.findById("fa")).thenReturn(Optional.of(new OriginalLanguage("fa", KAZAKH)));
        when(materialRepository.existsByOriginalLanguageCode("fa")).thenReturn(true);

        assertThatThrownBy(() -> service.delete("fa")).isInstanceOf(ConflictException.class);
        verify(originalLanguageRepository, never()).delete(any());
    }

    @Test
    void deleteUnusedLanguage() {
        OriginalLanguage fa = new OriginalLanguage("fa", KAZAKH);
        when(originalLanguageRepository.findById("fa")).thenReturn(Optional.of(fa));
        when(materialRepository.existsByOriginalLanguageCode("fa")).thenReturn(false);

        service.delete("fa");

        verify(originalLanguageRepository).delete(fa);
    }
}
