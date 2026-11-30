package com.library.muras.auth.controller;

import com.library.muras.auth.dal.dto.request.PermissionTemplateRequest;
import com.library.muras.auth.dal.dto.response.PermissionTemplateResponse;
import com.library.muras.auth.service.PermissionTemplateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/permission-templates")
public class PermissionTemplateController {

    private final PermissionTemplateService templateService;

    @GetMapping
    public List<PermissionTemplateResponse> getAll() {
        return templateService.getAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PermissionTemplateResponse create(@Valid @RequestBody PermissionTemplateRequest request) {
        return templateService.create(request);
    }

    @PutMapping("/{id}")
    public PermissionTemplateResponse update(@PathVariable UUID id,
                                             @Valid @RequestBody PermissionTemplateRequest request) {
        return templateService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        templateService.delete(id);
    }
}
