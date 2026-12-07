package com.library.muras.catalog.service;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.service.impl.CurrentUserService;
import com.library.muras.catalog.config.MaterialFileProperties;
import com.library.muras.catalog.dto.response.FileContent;
import com.library.muras.catalog.entity.Material;
import com.library.muras.catalog.entity.MaterialFile;
import com.library.muras.catalog.entity.MaterialType;
import com.library.muras.catalog.enums.AccessType;
import com.library.muras.catalog.enums.FileRole;
import com.library.muras.catalog.enums.MaterialFormat;
import com.library.muras.catalog.enums.MaterialStatus;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.ConflictException;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.catalog.exception.RangeNotSatisfiableException;
import com.library.muras.catalog.mapper.MaterialFileMapper;
import com.library.muras.catalog.repository.MaterialFileRepository;
import com.library.muras.catalog.repository.MaterialRepository;
import com.library.muras.catalog.repository.MaterialTypeRepository;
import com.library.muras.catalog.service.impl.MaterialFileServiceImpl;
import com.library.muras.common.storage.FileStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpRange;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.util.unit.DataSize;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MaterialFileServiceImplTest {

    @Mock MaterialFileRepository fileRepository;
    @Mock MaterialRepository materialRepository;
    @Mock MaterialTypeRepository materialTypeRepository;
    @Mock MaterialFileMapper fileMapper;
    @Mock CurrentUserService currentUserService;
    @Mock FileStorage fileStorage;

    MaterialFileServiceImpl service;

    private final User owner = user();
    private final Material material = new Material();
    private final MaterialType pdfType = new MaterialType(UUID.randomUUID(), "PDF");
    private final MaterialType imageType = new MaterialType(UUID.randomUUID(), "IMAGE");

    @BeforeEach
    void setUp() {
        MaterialFileProperties properties = new MaterialFileProperties(Map.of(
                MaterialFormat.PDF, DataSize.ofKilobytes(1),
                MaterialFormat.IMAGE, DataSize.ofKilobytes(1),
                MaterialFormat.AUDIO, DataSize.ofKilobytes(1),
                MaterialFormat.VIDEO, DataSize.ofKilobytes(1)));
        service = new MaterialFileServiceImpl(fileRepository, materialRepository, materialTypeRepository,
                fileMapper, new MaterialAccess(materialRepository), currentUserService,
                new FileTypeDetector(), fileStorage, properties);

        material.setId(UUID.randomUUID());
        material.setSlug("manas");
        material.setCreatedBy(owner);
        material.setMaterialStatus(MaterialStatus.DRAFT);
        material.setAccessType(AccessType.OPEN_ACCESS);

        when(currentUserService.getCurrentUser()).thenReturn(owner);
        when(materialRepository.findByIdAndEnabledTrue(material.getId())).thenReturn(Optional.of(material));
        when(materialTypeRepository.findByCode("PDF")).thenReturn(Optional.of(pdfType));
        when(materialTypeRepository.findByCode("IMAGE")).thenReturn(Optional.of(imageType));
        when(fileRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void primaryFileSetsMaterialType() {
        service.upload(material.getId(), pdf("book.pdf"), FileRole.PRIMARY);

        MaterialFile saved = savedFile();
        assertThat(saved.getContentType()).isEqualTo("application/pdf");
        assertThat(saved.getOriginalFileName()).isEqualTo("book.pdf");
        assertThat(saved.getStorageKey()).startsWith("materials/" + material.getId() + "/").endsWith(".pdf");
        assertThat(material.getMaterialType()).isEqualTo(pdfType);
        verify(fileStorage).put(eq(saved.getStorageKey()), any(), eq(saved.getSizeBytes()), eq("application/pdf"));
    }

    @Test
    void typeComesFromContentNotFromExtension() {
        service.upload(material.getId(), new MockMultipartFile("file", "scan.pdf", "application/pdf",
                FileSamples.PNG), FileRole.PRIMARY);

        assertThat(savedFile().getContentType()).isEqualTo("image/png");
        assertThat(material.getMaterialType()).isEqualTo(imageType);
    }

    @Test
    void newPrimaryReplacesOldOne() {
        MaterialFile old = file(FileRole.PRIMARY, "materials/old.pdf");
        when(fileRepository.findByMaterialIdAndFileRole(material.getId(), FileRole.PRIMARY)).thenReturn(List.of(old));

        service.upload(material.getId(), pdf("new.pdf"), FileRole.PRIMARY);

        verify(fileRepository).deleteAll(List.of(old));
        // вне транзакции удаление из хранилища выполняется сразу
        verify(fileStorage).delete("materials/old.pdf");
    }

    @Test
    void supplementaryFilesDoNotChangeTypeOrReplaceOthers() {
        material.setMaterialType(imageType);

        service.upload(material.getId(), pdf("appendix.pdf"), FileRole.SUPPLEMENTARY);

        assertThat(material.getMaterialType()).isEqualTo(imageType);
        verify(fileRepository, never()).findByMaterialIdAndFileRole(any(), any());
    }

    @Test
    void coverMustBeImage() {
        assertThatThrownBy(() -> service.upload(material.getId(), pdf("cover.pdf"), FileRole.COVER))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(fileStorage);
    }

    @Test
    void unsupportedFormatIsRejected() {
        MockMultipartFile text = new MockMultipartFile("file", "notes.pdf", "application/pdf", "hello".getBytes());

        assertThatThrownBy(() -> service.upload(material.getId(), text, FileRole.PRIMARY))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("text/plain");
        verifyNoInteractions(fileStorage);
    }

    @Test
    void tooLargeFileIsRejected() {
        byte[] big = new byte[2048];
        System.arraycopy("%PDF-1.7\n".getBytes(), 0, big, 0, 9);

        assertThatThrownBy(() -> service.upload(material.getId(),
                new MockMultipartFile("file", "big.pdf", "application/pdf", big), FileRole.PRIMARY))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("too large");
        verifyNoInteractions(fileStorage);
    }

    @Test
    void emptyFileIsRejected() {
        assertThatThrownBy(() -> service.upload(material.getId(),
                new MockMultipartFile("file", "a.pdf", "application/pdf", new byte[0]), FileRole.PRIMARY))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void cannotUploadWhileMaterialIsUnderReview() {
        material.setMaterialStatus(MaterialStatus.PENDING_REVIEW);

        assertThatThrownBy(() -> service.upload(material.getId(), pdf("book.pdf"), FileRole.PRIMARY))
                .isInstanceOf(ConflictException.class);
        verifyNoInteractions(fileStorage);
    }

    @Test
    void otherAdminDoesNotSeeMaterial() {
        when(currentUserService.getCurrentUser()).thenReturn(user());

        assertThatThrownBy(() -> service.upload(material.getId(), pdf("book.pdf"), FileRole.PRIMARY))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void deletingPrimaryClearsType() {
        material.setMaterialType(pdfType);
        MaterialFile primary = file(FileRole.PRIMARY, "materials/a.pdf");
        when(fileRepository.findByIdAndMaterialId(primary.getId(), material.getId())).thenReturn(Optional.of(primary));

        service.delete(material.getId(), primary.getId());

        assertThat(material.getMaterialType()).isNull();
        verify(fileRepository).delete(primary);
        verify(fileStorage).delete("materials/a.pdf");
    }

    @Test
    void deletingPrimaryPromotesFirstSupplementary() {
        material.setMaterialType(imageType);
        MaterialFile primary = file(FileRole.PRIMARY, "materials/a.pdf");
        MaterialFile second = file(FileRole.SUPPLEMENTARY, "materials/b.pdf");
        when(fileRepository.findByIdAndMaterialId(primary.getId(), material.getId())).thenReturn(Optional.of(primary));
        when(fileRepository.findByMaterialIdAndFileRole(material.getId(), FileRole.SUPPLEMENTARY))
                .thenReturn(List.of(second));

        service.delete(material.getId(), primary.getId());

        assertThat(second.getFileRole()).isEqualTo(FileRole.PRIMARY);
        assertThat(material.getMaterialType()).isEqualTo(pdfType);
    }

    @Test
    void makingFileMainKeepsOldMainAsSupplementary() {
        MaterialFile primary = file(FileRole.PRIMARY, "materials/a.pdf");
        MaterialFile photo = file(FileRole.SUPPLEMENTARY, "materials/b.png");
        photo.setContentType("image/png");
        when(fileRepository.findByIdAndMaterialId(photo.getId(), material.getId())).thenReturn(Optional.of(photo));
        when(fileRepository.findByMaterialIdAndFileRole(material.getId(), FileRole.PRIMARY))
                .thenReturn(List.of(primary));

        service.changeRole(material.getId(), photo.getId(), FileRole.PRIMARY);

        assertThat(photo.getFileRole()).isEqualTo(FileRole.PRIMARY);
        assertThat(primary.getFileRole()).isEqualTo(FileRole.SUPPLEMENTARY);
        assertThat(material.getMaterialType()).isEqualTo(imageType);
        verify(fileRepository, never()).delete(any());
        verifyNoInteractions(fileStorage);
    }

    @Test
    void pdfCannotBecomeCover() {
        MaterialFile appendix = file(FileRole.SUPPLEMENTARY, "materials/b.pdf");
        when(fileRepository.findByIdAndMaterialId(appendix.getId(), material.getId()))
                .thenReturn(Optional.of(appendix));

        assertThatThrownBy(() -> service.changeRole(material.getId(), appendix.getId(), FileRole.COVER))
                .isInstanceOf(BadRequestException.class);
        assertThat(appendix.getFileRole()).isEqualTo(FileRole.SUPPLEMENTARY);
    }

    @Test
    void publicDownloadOfReadOnlyMaterialIsForbidden() {
        material.setAccessType(AccessType.READ_ONLY);
        when(materialRepository.findBySlugAndMaterialStatusInAndEnabledTrue(eq("manas"), any()))
                .thenReturn(Optional.of(material));

        assertThatThrownBy(() -> service.downloadPublished("manas", UUID.randomUUID(), null, true))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void publicViewReturnsRequestedRange() {
        MaterialFile video = file(FileRole.PRIMARY, "materials/film.mp4");
        video.setSizeBytes(1000L);
        video.setContentType("video/mp4");
        InputStream part = new ByteArrayInputStream(new byte[100]);
        when(materialRepository.findBySlugAndMaterialStatusInAndEnabledTrue(eq("manas"), any()))
                .thenReturn(Optional.of(material));
        when(fileRepository.findByIdAndMaterialId(video.getId(), material.getId())).thenReturn(Optional.of(video));
        when(fileStorage.get("materials/film.mp4", 100, 199)).thenReturn(part);

        FileContent content = service.downloadPublished("manas", video.getId(),
                HttpRange.createByteRange(100, 199), false);

        assertThat(content.partial()).isTrue();
        assertThat(content.length()).isEqualTo(100);
        assertThat(content.totalSize()).isEqualTo(1000);
        assertThat(content.stream()).isSameAs(part);
    }

    @Test
    void rangeOutsideFileIsNotSatisfiable() {
        MaterialFile file = file(FileRole.PRIMARY, "materials/a.pdf");
        file.setSizeBytes(10L);
        when(fileRepository.findByIdAndMaterialId(file.getId(), material.getId())).thenReturn(Optional.of(file));

        assertThatThrownBy(() -> service.download(material.getId(), file.getId(), HttpRange.createByteRange(50, 60)))
                .isInstanceOf(RangeNotSatisfiableException.class);
        verify(fileStorage, never()).get(anyString(), anyLong(), anyLong());
    }

    @Test
    void unpublishedMaterialIsNotPublic() {
        when(materialRepository.findBySlugAndMaterialStatusInAndEnabledTrue(eq("draft"), any()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.downloadPublished("draft", UUID.randomUUID(), null, false))
                .isInstanceOf(NotFoundException.class);
        verify(fileStorage, never()).get(startsWith("materials"));
    }

    private MockMultipartFile pdf(String name) {
        return new MockMultipartFile("file", name, "application/pdf", "%PDF-1.7\n".getBytes());
    }

    private MaterialFile savedFile() {
        ArgumentCaptor<MaterialFile> captor = ArgumentCaptor.forClass(MaterialFile.class);
        verify(fileRepository).save(captor.capture());
        return captor.getValue();
    }

    private MaterialFile file(FileRole role, String key) {
        MaterialFile file = new MaterialFile();
        file.setId(UUID.randomUUID());
        file.setMaterial(material);
        file.setFileRole(role);
        file.setStorageKey(key);
        file.setSizeBytes(9L);
        file.setContentType("application/pdf");
        file.setOriginalFileName("a.pdf");
        return file;
    }

    private static User user() {
        User user = new User();
        user.setId(UUID.randomUUID());
        return user;
    }
}
