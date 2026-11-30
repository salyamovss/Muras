package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.requests.RecommendationsRequest;
import com.library.muras.catalog.dto.response.MaterialResponse;
import com.library.muras.catalog.dto.response.PublicMaterialResponse;
import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.entity.RecommendedMaterial;
import com.library.muras.catalog.enums.MaterialStatus;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.mapper.MaterialMapper;
import com.library.muras.catalog.mapper.PublicMaterialMapper;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.RecommendedMaterialRepository;
import com.library.muras.catalog.service.impl.RecommendationServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecommendationServiceImplTest {

    @Mock RecommendedMaterialRepository recommendedRepository;
    @Mock MaterialRepository materialRepository;
    @Mock MaterialMapper materialMapper;
    @Mock PublicMaterialMapper publicMaterialMapper;
    @InjectMocks RecommendationServiceImpl service;

    @Test
    void replaceKeepsGivenOrder() {
        Material first = material(MaterialStatus.PUBLISHED);
        Material second = material(MaterialStatus.PUBLISHED);
        when(materialRepository.findAllById(List.of(second.getId(), first.getId())))
                .thenReturn(List.of(first, second));
        when(materialMapper.toResponse(any())).thenReturn(mock(MaterialResponse.class));

        service.replace(new RecommendationsRequest(List.of(second.getId(), first.getId())));

        ArgumentCaptor<RecommendedMaterial> saved = ArgumentCaptor.forClass(RecommendedMaterial.class);
        verify(recommendedRepository).deleteAllInBulk();
        verify(recommendedRepository, times(2)).save(saved.capture());
        assertThat(saved.getAllValues()).extracting(RecommendedMaterial::getMaterial).containsExactly(second, first);
        assertThat(saved.getAllValues()).extracting(RecommendedMaterial::getPosition).containsExactly(0, 1);
    }

    @Test
    void replaceRejectsDraft() {
        Material draft = material(MaterialStatus.DRAFT);
        when(materialRepository.findAllById(List.of(draft.getId()))).thenReturn(List.of(draft));

        assertThatThrownBy(() -> service.replace(new RecommendationsRequest(List.of(draft.getId()))))
                .isInstanceOf(BadRequestException.class);
        verify(recommendedRepository, never()).deleteAllInBulk();
    }

    @Test
    void replaceRejectsDuplicates() {
        UUID id = UUID.randomUUID();
        assertThatThrownBy(() -> service.replace(new RecommendationsRequest(List.of(id, id))))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void emptyListClearsRecommendations() {
        when(materialRepository.findAllById(List.of())).thenReturn(List.of());

        assertThat(service.replace(new RecommendationsRequest(List.of()))).isEmpty();
        verify(recommendedRepository).deleteAllInBulk();
        verify(recommendedRepository, never()).save(any());
    }

    @Test
    void publicListSkipsUnpublishedAndRespectsLimit() {
        Material a = material(MaterialStatus.PUBLISHED);
        Material hidden = material(MaterialStatus.REJECTED);
        Material b = material(MaterialStatus.DELETE_REQUESTED);
        Material c = material(MaterialStatus.PUBLISHED);
        when(recommendedRepository.findAllByOrderByPositionAsc()).thenReturn(List.of(
                new RecommendedMaterial(a, 0), new RecommendedMaterial(hidden, 1),
                new RecommendedMaterial(b, 2), new RecommendedMaterial(c, 3)));
        PublicMaterialResponse ra = mock(PublicMaterialResponse.class);
        PublicMaterialResponse rb = mock(PublicMaterialResponse.class);
        when(publicMaterialMapper.toResponse(a)).thenReturn(ra);
        when(publicMaterialMapper.toResponse(b)).thenReturn(rb);

        assertThat(service.getPublicRecommendations(2)).containsExactly(ra, rb);
        verifyNoInteractions(materialRepository);
    }

    @Test
    @SuppressWarnings("unchecked")
    void publicListFallsBackToLatest() {
        Material latest = material(MaterialStatus.PUBLISHED);
        when(recommendedRepository.findAllByOrderByPositionAsc()).thenReturn(List.of());
        when(materialRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(latest)));
        PublicMaterialResponse response = mock(PublicMaterialResponse.class);
        when(publicMaterialMapper.toResponse(latest)).thenReturn(response);

        assertThat(service.getPublicRecommendations(8)).containsExactly(response);
    }

    @Test
    void publicLimitIsChecked() {
        assertThatThrownBy(() -> service.getPublicRecommendations(0)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.getPublicRecommendations(25)).isInstanceOf(BadRequestException.class);
    }

    private static Material material(MaterialStatus status) {
        Material material = new Material();
        material.setId(UUID.randomUUID());
        material.setMaterialStatus(status);
        material.setEnabled(true);
        return material;
    }
}
