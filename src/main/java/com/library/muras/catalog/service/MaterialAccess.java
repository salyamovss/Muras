package com.library.muras.catalog.service;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.dal.enums.Role;
import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.enums.MaterialStatus;
import com.library.muras.catalog.exception.ConflictException;
import com.library.muras.catalog.exception.ErrorCode;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.repository.MaterialRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.util.UUID;

// общие проверки доступа к материалу для админки (материал, его файлы)
@Component
@RequiredArgsConstructor
public class MaterialAccess {

    private final MaterialRepository materialRepository;

    // админ видит только свои материалы, чужой выглядит как несуществующий (404)
    public Material findVisible(UUID materialId, User user) {
        Material material = materialRepository.findByIdAndEnabledTrue(materialId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.MATERIAL_NOT_FOUND, "Material Not Found: " + materialId));
        if (!isSuperAdmin(user) && !isOwner(material, user)) {
            throw new NotFoundException(ErrorCode.MATERIAL_NOT_FOUND, "Material Not Found: " + materialId);
        }
        return material;
    }

    public boolean isSuperAdmin(User user) {
        return user.getRole() == Role.SUPERADMIN;
    }

    public boolean isOwner(Material material, User user) {
        return material.getCreatedBy() != null && material.getCreatedBy().getId().equals(user.getId());
    }

    public void requireSuperAdmin(User user) {
        if (!isSuperAdmin(user)) {
            throw new AccessDeniedException("Only superadmin can do this");
        }
    }

    public boolean isOwnerEditableStatus(MaterialStatus status) {
        return status == MaterialStatus.DRAFT || status == MaterialStatus.REJECTED;
    }

    // владелец правит DRAFT и REJECTED; суперадмин правит материал на проверке и опубликованный
    // (опубликованный правится сразу на сайте, например чтобы заменить тяжёлый файл)
    public void requireEditable(Material material, User user) {
        MaterialStatus status = material.getMaterialStatus();
        boolean byOwner = isOwner(material, user) && isOwnerEditableStatus(status);
        boolean bySuperAdmin = isSuperAdmin(user) && (status == MaterialStatus.PENDING_REVIEW
                || status == MaterialStatus.PUBLISHED || status == MaterialStatus.ARCHIVED);
        if (!byOwner && !bySuperAdmin) {
            throw new ConflictException(ErrorCode.MATERIAL_STATUS_CHANGED, "Material cannot be edited in status: " + status);
        }
    }
}
