package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.requests.CountrySaveRequest;
import com.library.muras.catalog.dto.requests.VisibilityRequest;
import com.library.muras.catalog.dto.response.CountryResponse;
import com.library.muras.catalog.service.CountryCoverService;
import com.library.muras.catalog.service.CountryService;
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
@RequestMapping("/api/v1/countries")
@RequiredArgsConstructor
public class CountryController {
    private final CountryService countryService;
    private final CountryCoverService coverService;

    @GetMapping
    public ResponseEntity<List<CountryResponse>> search(@RequestParam(required = false) String search) {
        return ResponseEntity.ok(countryService.search(search));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CountryResponse> getById(@PathVariable("id") UUID id) {
        return ResponseEntity.ok(countryService.getById(id));
    }

    @PostMapping
    public ResponseEntity<CountryResponse> create(@Valid @RequestBody CountrySaveRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(countryService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CountryResponse> update(@PathVariable("id") UUID id,
                                                  @Valid @RequestBody CountrySaveRequest request) {
        return ResponseEntity.ok(countryService.update(id, request));
    }

    @PatchMapping("/{id}/visibility")
    public ResponseEntity<CountryResponse> setVisibility(@PathVariable("id") UUID id,
                                                         @Valid @RequestBody VisibilityRequest request) {
        return ResponseEntity.ok(countryService.setVisible(id, request.visible()));
    }

    @PutMapping("/{id}/default")
    public ResponseEntity<CountryResponse> makeDefault(@PathVariable("id") UUID id) {
        return ResponseEntity.ok(countryService.makeDefault(id));
    }

    @PutMapping(path = "/{id}/cover", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CountryResponse> uploadCover(@PathVariable("id") UUID id,
                                                       @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(coverService.upload(id, file));
    }

    @DeleteMapping("/{id}/cover")
    public ResponseEntity<CountryResponse> deleteCover(@PathVariable("id") UUID id) {
        return ResponseEntity.ok(coverService.delete(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") UUID id,
                                       @RequestParam(defaultValue = "false") boolean withMaterials,
                                       Authentication authentication) {
        if (withMaterials && !isSuperadmin(authentication)) {
            throw new AccessDeniedException("Only superadmin can delete materials together with the entry");
        }
        countryService.delete(id, withMaterials);
        return ResponseEntity.noContent().build();
    }

    private static boolean isSuperadmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_SUPERADMIN".equals(authority.getAuthority()));
    }
}
