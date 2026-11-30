package com.library.muras.notification.service;

import com.library.muras.notification.dto.response.SupportPageResponse;
import org.springframework.web.multipart.MultipartFile;

public interface SupportQrService {
    SupportPageResponse getPage();

    QrImage getQr();

    SupportPageResponse upload(MultipartFile file);

    SupportPageResponse delete();

    record QrImage(byte[] content, String contentType) {
    }
}
