package com.library.muras.auth.service.impl;

import com.library.muras.auth.dal.dto.request.PermissionTemplateRequest;
import com.library.muras.auth.dal.dto.response.PermissionTemplateResponse;
import com.library.muras.auth.dal.entity.PermissionTemplate;
import com.library.muras.auth.dal.enums.Permission;
import com.library.muras.auth.dal.repository.PermissionTemplateRepository;
import com.library.muras.auth.service.PermissionTemplateService;
import com.library.muras.catalog.exception.ConflictException;
import com.library.muras.catalog.exception.ErrorCode;
import com.library.muras.catalog.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

// шаблон только подставляет галочки в форму пользователя;
// уже выданные права при изменении шаблона не меняются
@Service
@RequiredArgsConstructor
public class PermissionTemplateServiceImpl implements PermissionTemplateService {

    private final PermissionTemplateRepository repository;

    @Override
    @Transactional(readOnly = true)
    public List<PermissionTemplateResponse> getAll() {
        return repository.findAllByOrderByNameAsc().stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional
    public PermissionTemplateResponse create(PermissionTemplateRequest request) {
        PermissionTemplate template = new PermissionTemplate();
        apply(template, request);
        return toResponse(repository.saveAndFlush(template));
    }

    @Override
    @Transactional
    public PermissionTemplateResponse update(UUID id, PermissionTemplateRequest request) {
        PermissionTemplate template = find(id);
        apply(template, request);
        return toResponse(repository.saveAndFlush(template));
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        repository.delete(find(id));
    }

    private void apply(PermissionTemplate template, PermissionTemplateRequest request) {
        String name = request.name().trim();
        repository.findByNameIgnoreCase(name)
                .filter(other -> !other.getId().equals(template.getId()))
                .ifPresent(other -> {
                    throw new ConflictException(ErrorCode.TEMPLATE_EXISTS, "Template with this name already exists");
                });
        template.setName(name);
        String description = request.description() == null ? null : request.description().trim();
        template.setDescription(description == null || description.isEmpty() ? null : description);
        template.setPermissions(request.permissions().isEmpty()
                ? EnumSet.noneOf(Permission.class)
                : EnumSet.copyOf(request.permissions()));
    }

    private PermissionTemplate find(UUID id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException(ErrorCode.TEMPLATE_NOT_FOUND, "Template Not Found: " + id));
    }

    private PermissionTemplateResponse toResponse(PermissionTemplate template) {
        return new PermissionTemplateResponse(template.getId(), template.getName(), template.getDescription(),
                template.getPermissions(), template.getUpdatedAt());
    }
}
