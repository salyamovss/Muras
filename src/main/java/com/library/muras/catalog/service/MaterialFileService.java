package com.library.muras.catalog.service;

import com.library.muras.catalog.dto.response.FileContent;
import com.library.muras.catalog.dto.response.MaterialFileResponse;
import com.library.muras.catalog.enums.FileRole;
import org.springframework.http.HttpRange;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface MaterialFileService {

    MaterialFileResponse upload(UUID materialId, MultipartFile file, FileRole role);

    List<MaterialFileResponse> getFiles(UUID materialId);

    void delete(UUID materialId, UUID fileId);

    MaterialFileResponse changeRole(UUID materialId, UUID fileId, FileRole role);

    FileContent download(UUID materialId, UUID fileId, HttpRange range);

    FileContent downloadPublished(String slug, UUID fileId, HttpRange range, boolean asAttachment);
}
