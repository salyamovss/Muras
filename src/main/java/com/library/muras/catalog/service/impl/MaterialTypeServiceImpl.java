package com.library.muras.catalog.service.impl;

import com.library.muras.catalog.dto.response.MaterialTypeResponse;
import com.library.muras.catalog.dto.response.PublicReferenceResponse;
import com.library.muras.catalog.entity.MaterialType;
import com.library.muras.catalog.entity.MaterialTypeTranslation;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.MaterialTypeRepository;
import com.library.muras.catalog.repository.MaterialTypeTranslationRepository;
import com.library.muras.catalog.repository.UsageCount;
import com.library.muras.catalog.service.MaterialTypeService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MaterialTypeServiceImpl implements MaterialTypeService {
    private final MaterialTypeRepository materialTypeRepository;
    private final MaterialTypeTranslationRepository translationRepository;
    private final MaterialRepository materialRepository;

    @Transactional(readOnly = true)
    @Override
    public List<MaterialTypeResponse> getAll() {
        Map<UUID, Map<String, String>> names = namesByType();
        Map<String, Long> counts = UsageCount.toMap(materialRepository.countByMaterialType());
        return types().stream()
                .map(type -> new MaterialTypeResponse(type.getCode(),
                        names.getOrDefault(type.getId(), Map.of()),
                        counts.getOrDefault(type.getCode(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    @Override
    public List<PublicReferenceResponse> getPublic() {
        Map<UUID, Map<String, String>> names = namesByType();
        return types().stream()
                .map(type -> new PublicReferenceResponse(type.getCode(), names.getOrDefault(type.getId(), Map.of())))
                .toList();
    }

    private List<MaterialType> types() {
        return materialTypeRepository.findAll(Sort.by("code"));
    }

    private Map<UUID, Map<String, String>> namesByType() {
        return translationRepository.findAllBy().stream()
                .collect(Collectors.groupingBy(t -> t.getMaterialType().getId(),
                        Collectors.toMap(t -> t.getLanguage().getCode(), MaterialTypeTranslation::getName)));
    }
}
