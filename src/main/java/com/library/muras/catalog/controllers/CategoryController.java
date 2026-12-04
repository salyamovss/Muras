package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.requests.CategorySaveRequest;
import com.library.muras.catalog.dto.requests.VisibilityRequest;
import com.library.muras.catalog.dto.response.CategoryResponse;
import com.library.muras.catalog.service.CategoryCoverService;
import com.library.muras.catalog.service.CategoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
public class CategoryController {
    private final CategoryService categoryService;
    private final CategoryCoverService coverService;

    @GetMapping
    public ResponseEntity<List<CategoryResponse>> search(@RequestParam(required = false) String search) {
        return ResponseEntity.ok(categoryService.search(search));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CategoryResponse> getById(@PathVariable("id") UUID id) {
        return ResponseEntity.ok(categoryService.getById(id));
    }

    @PostMapping
    public ResponseEntity<CategoryResponse> create(@Valid @RequestBody CategorySaveRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(categoryService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CategoryResponse> update(@PathVariable("id") UUID id,
                                                   @Valid @RequestBody CategorySaveRequest request) {
        return ResponseEntity.ok(categoryService.update(id, request));
    }

    @PatchMapping("/{id}/visibility")
    public ResponseEntity<CategoryResponse> setVisibility(@PathVariable("id") UUID id,
                                                          @Valid @RequestBody VisibilityRequest request) {
        return ResponseEntity.ok(categoryService.setVisible(id, request.visible()));
    }

    @PutMapping(path = "/{id}/cover", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CategoryResponse> uploadCover(@PathVariable("id") UUID id,
                                                        @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(coverService.upload(id, file));
    }

    @DeleteMapping("/{id}/cover")
    public ResponseEntity<CategoryResponse> deleteCover(@PathVariable("id") UUID id) {
        return ResponseEntity.ok(coverService.delete(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") UUID id,
                                       @RequestParam(defaultValue = "false") boolean withMaterials,
                                       Authentication authentication) {
        if (withMaterials && !isSuperadmin(authentication)) {
            throw new AccessDeniedException("Only superadmin can delete materials together with the entry");
        }
        categoryService.delete(id, withMaterials);
        return ResponseEntity.noContent().build();
    }

    private static boolean isSuperadmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_SUPERADMIN".equals(authority.getAuthority()));
    }
}
