package com.library.muras.catalog.service.impl;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.service.impl.CurrentUserService;
import com.library.muras.catalog.config.MaterialFileProperties;
import com.library.muras.catalog.dto.response.FileContent;
import com.library.muras.catalog.dto.response.MaterialFileResponse;
import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.entity.MaterialFile;
import com.library.muras.catalog.entity.MaterialType;
import com.library.muras.catalog.enums.AccessType;
import com.library.muras.catalog.enums.FileRole;
import com.library.muras.catalog.enums.MaterialFormat;
import com.library.muras.catalog.enums.MaterialStatus;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.ErrorCode;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.exception.RangeNotSatisfiableException;
import com.library.muras.catalog.mapper.MaterialFileMapper;
import com.library.muras.catalog.repository.MaterialFileRepository;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.MaterialTypeRepository;
import com.library.muras.catalog.service.FileTypeDetector;
import com.library.muras.catalog.service.MaterialAccess;
import com.library.muras.catalog.service.MaterialFileService;
import com.library.muras.common.storage.FileStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpRange;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class MaterialFileServiceImpl implements MaterialFileService {

    private static final List<MaterialStatus> PUBLIC_STATUSES =
            List.of(MaterialStatus.PUBLISHED, MaterialStatus.DELETE_REQUESTED);

    private final MaterialFileRepository fileRepository;
    private final MaterialRepository materialRepository;
    private final MaterialTypeRepository materialTypeRepository;
    private final MaterialFileMapper fileMapper;
    private final MaterialAccess materialAccess;
    private final CurrentUserService currentUserService;
    private final FileTypeDetector fileTypeDetector;
    private final FileStorage fileStorage;
    private final MaterialFileProperties properties;

    @Transactional
    @Override
    public MaterialFileResponse upload(UUID materialId, MultipartFile file, FileRole role) {
        User currentUser = currentUserService.getCurrentUser();
        Material material = materialAccess.findVisible(materialId, currentUser);
        materialAccess.requireEditable(material, currentUser);

        if (file == null || file.isEmpty()) {
            throw new BadRequestException(ErrorCode.FILE_EMPTY, "File is empty");
        }
        String fileName = cleanFileName(file.getOriginalFilename());
        String contentType = detectContentType(file, fileName);
        MaterialFormat format = MaterialFormat.fromContentType(contentType)
                .orElseThrow(() -> new BadRequestException(ErrorCode.FILE_FORMAT_UNSUPPORTED,
                        "Unsupported file format: " + contentType));
        if (role == FileRole.COVER && format != MaterialFormat.IMAGE) {
            throw new BadRequestException(ErrorCode.IMAGE_TYPE_UNSUPPORTED, "Cover must be a JPG or PNG image",
                    Map.of("formats", "JPG, PNG"));
        }
        long maxBytes = properties.maxBytes(format);
        if (file.getSize() > maxBytes) {
            long maxMb = DataSize.ofBytes(maxBytes).toMegabytes();
            throw new BadRequestException(ErrorCode.FILE_TOO_LARGE, "File is too large for " + format + ", max "
                    + maxMb + " MB", Map.of("format", format.name(), "maxMb", maxMb));
        }

        // основной файл и обложка у материала по одному: новый заменяет старый
        if (role != FileRole.SUPPLEMENTARY) {
            List<MaterialFile> replaced = fileRepository.findByMaterialIdAndFileRole(materialId, role);
            fileRepository.deleteAll(replaced);
            fileRepository.flush();
            replaced.forEach(old -> deleteFromStorageAfterCommit(old.getStorageKey()));
        }

        String key = storageKey(materialId, fileName);
        try (InputStream in = file.getInputStream()) {
            fileStorage.put(key, in, file.getSize(), contentType);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read uploaded file", e);
        }
        deleteFromStorageOnRollback(key);

        MaterialFile entity = new MaterialFile();
        entity.setMaterial(material);
        entity.setStorageKey(key);
        entity.setOriginalFileName(fileName);
        entity.setContentType(contentType);
        entity.setSizeBytes(file.getSize());
        entity.setFileRole(role);
        MaterialFile saved = fileRepository.save(entity);

        if (role == FileRole.PRIMARY) {
            material.setMaterialType(findType(format));
            materialRepository.save(material);
        }
        return fileMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    @Override
    public List<MaterialFileResponse> getFiles(UUID materialId) {
        User currentUser = currentUserService.getCurrentUser();
        materialAccess.findVisible(materialId, currentUser);
        return fileMapper.toResponses(fileRepository.findByMaterialIdOrderByCreatedAtAsc(materialId));
    }

    @Transactional
    @Override
    public void delete(UUID materialId, UUID fileId) {
        User currentUser = currentUserService.getCurrentUser();
        Material material = materialAccess.findVisible(materialId, currentUser);
        materialAccess.requireEditable(material, currentUser);
        MaterialFile file = findFile(materialId, fileId);

        fileRepository.delete(file);
        fileRepository.flush();
        if (file.getFileRole() == FileRole.PRIMARY) {
            promoteFirstSupplementary(material, file);
        }
        deleteFromStorageAfterCommit(file.getStorageKey());
    }

    @Transactional
    @Override
    public MaterialFileResponse changeRole(UUID materialId, UUID fileId, FileRole role) {
        User currentUser = currentUserService.getCurrentUser();
        Material material = materialAccess.findVisible(materialId, currentUser);
        materialAccess.requireEditable(material, currentUser);
        MaterialFile file = findFile(materialId, fileId);
        FileRole previous = file.getFileRole();
        if (previous == role) {
            return fileMapper.toResponse(file);
        }

        MaterialFormat format = formatOf(file);
        if (role == FileRole.COVER && format != MaterialFormat.IMAGE) {
            throw new BadRequestException(ErrorCode.IMAGE_TYPE_UNSUPPORTED, "Cover must be a JPG or PNG image",
                    Map.of("formats", "JPG, PNG"));
        }

        // прежний основной файл или обложка не удаляются, а становятся дополнительными
        if (role != FileRole.SUPPLEMENTARY) {
            for (MaterialFile other : fileRepository.findByMaterialIdAndFileRole(materialId, role)) {
                other.setFileRole(FileRole.SUPPLEMENTARY);
                fileRepository.save(other);
            }
            // уникальный индекс разрешает один основной файл и одну обложку: роль освобождаем до записи новой
            fileRepository.flush();
        }
        file.setFileRole(role);
        MaterialFile saved = fileRepository.saveAndFlush(file);

        if (role == FileRole.PRIMARY) {
            material.setMaterialType(findType(format));
            materialRepository.save(material);
        } else if (previous == FileRole.PRIMARY) {
            promoteFirstSupplementary(material, file);
        }
        return fileMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    @Override
    public FileContent download(UUID materialId, UUID fileId, HttpRange range) {
        User currentUser = currentUserService.getCurrentUser();
        materialAccess.findVisible(materialId, currentUser);
        return read(findFile(materialId, fileId), range);
    }

    @Transactional(readOnly = true)
    @Override
    public FileContent downloadPublished(String slug, UUID fileId, HttpRange range, boolean asAttachment) {
        Material material = materialRepository
                .findBySlugAndMaterialStatusInAndEnabledTrue(slug, PUBLIC_STATUSES)
                .orElseThrow(() -> new NotFoundException(ErrorCode.MATERIAL_NOT_FOUND, "Material Not Found: " + slug));
        // READ_ONLY: файл можно смотреть на сайте, но не скачивать
        if (asAttachment && material.getAccessType() != AccessType.OPEN_ACCESS) {
            throw new AccessDeniedException("Material is read only");
        }
        return read(findFile(material.getId(), fileId), range);
    }

    private FileContent read(MaterialFile file, HttpRange range) {
        long total = file.getSizeBytes();
        if (range == null) {
            InputStream stream = fileStorage.get(file.getStorageKey());
            return new FileContent(stream, file.getContentType(), file.getOriginalFileName(),
                    0, total - 1, total, false);
        }
        long start = range.getRangeStart(total);
        long end = range.getRangeEnd(total);
        if (start < 0 || start >= total || start > end) {
            throw new RangeNotSatisfiableException(total);
        }
        InputStream stream = fileStorage.get(file.getStorageKey(), start, end);
        return new FileContent(stream, file.getContentType(), file.getOriginalFileName(), start, end, total, true);
    }

    private MaterialFile findFile(UUID materialId, UUID fileId) {
        return fileRepository.findByIdAndMaterialId(fileId, materialId)
                .orElseThrow(() -> new NotFoundException(ErrorCode.FILE_NOT_FOUND, "File Not Found: " + fileId));
    }

    // без основного файла материал не отправить, поэтому его место занимает первый дополнительный
    private void promoteFirstSupplementary(Material material, MaterialFile former) {
        MaterialFile next = fileRepository.findByMaterialIdAndFileRole(material.getId(), FileRole.SUPPLEMENTARY)
                .stream()
                .filter(f -> !f.getId().equals(former.getId()))
                .min(Comparator.comparing(MaterialFile::getCreatedAt,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .orElse(null);
        if (next == null) {
            material.setMaterialType(null);
        } else {
            next.setFileRole(FileRole.PRIMARY);
            fileRepository.save(next);
            material.setMaterialType(findType(formatOf(next)));
        }
        materialRepository.save(material);
    }

    private MaterialFormat formatOf(MaterialFile file) {
        return MaterialFormat.fromContentType(file.getContentType())
                .orElseThrow(() -> new IllegalStateException("Unknown stored content type: " + file.getContentType()));
    }

    private MaterialType findType(MaterialFormat format) {
        return materialTypeRepository.findByCode(format.name())
                .orElseThrow(() -> new IllegalStateException("Material type is missing in database: " + format));
    }

    private String detectContentType(MultipartFile file, String fileName) {
        try (InputStream in = file.getInputStream()) {
            return fileTypeDetector.detect(in, fileName);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read uploaded file", e);
        }
    }

    private static String cleanFileName(String name) {
        String clean = StringUtils.getFilename(StringUtils.cleanPath(name == null ? "" : name)).strip();
        if (clean.isEmpty()) {
            return "file";
        }
        return clean.length() > 255 ? clean.substring(clean.length() - 255) : clean;
    }

    private static String storageKey(UUID materialId, String fileName) {
        String key = "materials/" + materialId + "/" + UUID.randomUUID();
        String extension = StringUtils.getFilenameExtension(fileName);
        if (extension != null && extension.matches("[A-Za-z0-9]{1,10}")) {
            key += "." + extension.toLowerCase(Locale.ROOT);
        }
        return key;
    }

    // объект в хранилище удаляем только после коммита, иначе при откате БД ссылалась бы на пустоту
    private void deleteFromStorageAfterCommit(String key) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            deleteQuietly(key);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                deleteQuietly(key);
            }
        });
    }

    private void deleteFromStorageOnRollback(String key) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    deleteQuietly(key);
                }
            }
        });
    }

    private void deleteQuietly(String key) {
        try {
            fileStorage.delete(key);
        } catch (RuntimeException e) {
            log.warn("Could not delete {} from storage", key, e);
        }
    }
}
