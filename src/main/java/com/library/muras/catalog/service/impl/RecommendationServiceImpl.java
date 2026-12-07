package com.library.muras.catalog.service.impl;

import com.library.muras.catalog.dto.requests.RecommendationsRequest;
import com.library.muras.catalog.dto.response.MaterialResponse;
import com.library.muras.catalog.dto.response.PublicMaterialResponse;
import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.entity.RecommendedMaterial;
import com.library.muras.catalog.enums.MaterialStatus;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.ErrorCode;
import com.library.muras.catalog.mapper.MaterialMapper;
import com.library.muras.catalog.mapper.PublicMaterialMapper;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.RecommendedMaterialRepository;
import com.library.muras.catalog.service.RecommendationService;
import com.library.muras.catalog.specification.MaterialSpecification;
import com.library.muras.common.Pages;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RecommendationServiceImpl implements RecommendationService {

    public static final int MAX_LIMIT = 24;

    private final RecommendedMaterialRepository recommendedRepository;
    private final MaterialRepository materialRepository;
    private final MaterialMapper materialMapper;
    private final PublicMaterialMapper publicMaterialMapper;

    @Override
    @Transactional(readOnly = true)
    public List<MaterialResponse> getRecommendations() {
        return recommendedRepository.findAllByOrderByPositionAsc().stream()
                .map(RecommendedMaterial::getMaterial)
                .map(materialMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public List<MaterialResponse> replace(RecommendationsRequest request) {
        List<UUID> ids = request.materialIds();
        if (new HashSet<>(ids).size() != ids.size()) {
            throw new BadRequestException(ErrorCode.RECOMMENDATIONS_REPEAT, "Materials must not repeat");
        }

        Map<UUID, Material> found = materialRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Material::getId, Function.identity()));
        List<Material> materials = ids.stream().map(id -> {
            Material material = found.get(id);
            if (material == null || !isPublic(material)) {
                throw new BadRequestException(ErrorCode.RECOMMENDATION_NOT_PUBLISHED, "Only published materials can be recommended: " + id);
            }
            return material;
        }).toList();

        recommendedRepository.deleteAllInBulk();
        for (int i = 0; i < materials.size(); i++) {
            recommendedRepository.save(new RecommendedMaterial(materials.get(i), i));
        }
        return materials.stream().map(materialMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PublicMaterialResponse> getPublicRecommendations(int limit) {
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new BadRequestException(ErrorCode.INVALID_PARAMETER, "limit must be between 1 and " + MAX_LIMIT);
        }

        // снятые с публикации остаются в списке суперадмина, но на сайт не попадают
        List<Material> chosen = recommendedRepository.findAllByOrderByPositionAsc().stream()
                .map(RecommendedMaterial::getMaterial)
                .filter(RecommendationServiceImpl::isPublic)
                .limit(limit)
                .toList();
        if (chosen.isEmpty()) {
            chosen = materialRepository.findAll(MaterialSpecification.isPublished(),
                    Pages.of(0, limit, Sort.by(Sort.Direction.DESC, "publishedAt"))).getContent();
        }
        return chosen.stream().map(publicMaterialMapper::toResponse).toList();
    }

    private static boolean isPublic(Material material) {
        return material.isEnabled()
                && (material.getMaterialStatus() == MaterialStatus.PUBLISHED
                || material.getMaterialStatus() == MaterialStatus.DELETE_REQUESTED);
    }
}
