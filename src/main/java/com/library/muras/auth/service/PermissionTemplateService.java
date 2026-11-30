package com.library.muras.auth.service;

import com.library.muras.auth.dal.dto.request.PermissionTemplateRequest;
import com.library.muras.auth.dal.dto.response.PermissionTemplateResponse;

import java.util.List;
import java.util.UUID;

public interface PermissionTemplateService {

    List<PermissionTemplateResponse> getAll();

    PermissionTemplateResponse create(PermissionTemplateRequest request);

    PermissionTemplateResponse update(UUID id, PermissionTemplateRequest request);

    void delete(UUID id);
}
