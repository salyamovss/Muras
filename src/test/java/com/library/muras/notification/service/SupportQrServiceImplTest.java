package com.library.muras.notification.service;

import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.service.FileTypeDetector;
import com.library.muras.common.storage.FileStorage;
import com.library.muras.notification.entity.SiteSetting;
import com.library.muras.notification.repository.SiteSettingRepository;
import com.library.muras.notification.service.impl.SupportQrServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SupportQrServiceImplTest {

    private final SiteSettingRepository settingRepository = mock(SiteSettingRepository.class);
    private final FileStorage fileStorage = mock(FileStorage.class);
    private final FileTypeDetector detector = mock(FileTypeDetector.class);
    private final SupportQrServiceImpl service = new SupportQrServiceImpl(settingRepository, fileStorage, detector);

    private final MockMultipartFile png = new MockMultipartFile("file", "qr.png", "image/png", new byte[]{1, 2, 3});

    @Test
    void replacesOldImage() throws Exception {
        SiteSetting setting = new SiteSetting(SiteSetting.SUPPORT_QR);
        setting.setValue("site/support-qr-old.png");
        setting.setUpdatedAt(Instant.EPOCH);
        when(settingRepository.findById(SiteSetting.SUPPORT_QR)).thenReturn(Optional.of(setting));
        when(detector.detect(any(), any())).thenReturn("image/png");

        assertThat(service.upload(png).qrVersion()).isPositive();

        verify(fileStorage).put(startsWith("site/support-qr-"), any(), eq(3L), eq("image/png"));
        verify(fileStorage).delete("site/support-qr-old.png");
        assertThat(setting.getValue()).endsWith(".png").isNotEqualTo("site/support-qr-old.png");
    }

    @Test
    void rejectsNonImages() throws Exception {
        when(detector.detect(any(), any())).thenReturn("application/pdf");

        assertThatThrownBy(() -> service.upload(png)).isInstanceOf(BadRequestException.class);
        verify(fileStorage, never()).put(any(), any(), anyLong(), any());
    }

    @Test
    void noQrMeansNoVersion() {
        when(settingRepository.findById(SiteSetting.SUPPORT_QR)).thenReturn(Optional.empty());

        assertThat(service.getPage().qrVersion()).isNull();
    }
}
