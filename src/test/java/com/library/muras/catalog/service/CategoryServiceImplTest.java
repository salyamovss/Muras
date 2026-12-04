package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.requests.CategorySaveRequest;
import com.library.muras.catalog.dto.response.CategoryResponse;
import com.library.muras.catalog.dto.response.PublicCategoryResponse;
import com.library.muras.catalog.entity.Category;
import com.library.muras.catalog.exception.ConflictException;
import com.library.muras.catalog.repository.CategoryRepository;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.service.impl.CategoryServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import com.library.muras.catalog.service.MaterialPurgeService;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryServiceImplTest {

    private static final Map<String, String> HISTORY = Map.of("ky", "Тарых", "ru", "История", "en", "History");

    @Mock
    CategoryRepository categoryRepository;
    @Mock
    MaterialRepository materialRepository;
    @Mock
    MaterialPurgeService purgeService;
    @InjectMocks
    CategoryServiceImpl service;

    private static Category category(String slug, boolean visible) {
        return new Category(UUID.randomUUID(), slug, new HashMap<>(HISTORY), new HashMap<>(), null, null, visible, new HashSet<>());
    }

    @Test
    void createRejectsDuplicateSlug() {
        when(categoryRepository.existsBySlug("history")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new CategorySaveRequest("history", HISTORY, null, null)))
                .isInstanceOf(ConflictException.class);
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void createCanStartHidden() {
        when(categoryRepository.existsBySlug("history")).thenReturn(false);
        when(categoryRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        CategoryResponse created = service.create(new CategorySaveRequest("history", HISTORY, null, false));

        assertThat(created.visible()).isFalse();
        assertThat(created.materialsCount()).isZero();
    }

    @Test
    void updateChangesSlugNamesAndVisibility() {
        Category category = category("histroy", true);
        when(categoryRepository.findById(category.getId())).thenReturn(Optional.of(category));
        when(categoryRepository.existsBySlugAndIdNot("history", category.getId())).thenReturn(false);
        when(categoryRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(materialRepository.countByCategories_IdAndEnabledTrue(category.getId())).thenReturn(3L);

        Map<String, String> names = Map.of("ky", "Тарых", "ru", "История и культура", "en", "History");
        CategoryResponse updated = service.update(category.getId(), new CategorySaveRequest("history", names, null, false));

        assertThat(updated.slug()).isEqualTo("history");
        assertThat(updated.names()).isEqualTo(names);
        assertThat(updated.visible()).isFalse();
        assertThat(updated.materialsCount()).isEqualTo(3);
    }

    @Test
    void usedCategoryCannotBeDeleted() {
        Category category = category("history", true);
        when(categoryRepository.findById(category.getId())).thenReturn(Optional.of(category));
        when(materialRepository.existsByCategories_IdAndEnabledTrue(category.getId())).thenReturn(true);

        assertThatThrownBy(() -> service.delete(category.getId(), false)).isInstanceOf(ConflictException.class);
        verify(categoryRepository, never()).delete(any());
        verifyNoInteractions(purgeService);
    }

    @Test
    void categoryIsDeletedWithItsMaterials() {
        Category category = category("test", true);
        UUID material = UUID.randomUUID();
        when(categoryRepository.findById(category.getId())).thenReturn(Optional.of(category));
        when(materialRepository.findIdsByCategoryId(category.getId())).thenReturn(List.of(material));

        service.delete(category.getId(), true);

        verify(purgeService).purge(List.of(material));
        verify(categoryRepository).delete(category);
    }

    @Test
    void publicListComesFromVisibleOnly() {
        Category category = category("history", true);
        when(categoryRepository.findByVisibleTrueOrderBySlug()).thenReturn(List.of(category));

        assertThat(service.getVisible())
                .containsExactly(new PublicCategoryResponse(category.getId(), "history", HISTORY, Map.of(), null));
        verify(categoryRepository, never()).findAll();
    }
}
