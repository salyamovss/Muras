package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.requests.CountrySaveRequest;
import com.library.muras.catalog.dto.requests.VisibilityRequest;
import com.library.muras.catalog.dto.response.CountryResponse;
import com.library.muras.catalog.service.CountryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/countries")
@RequiredArgsConstructor
public class CountryController {
    private final CountryService countryService;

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

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") UUID id) {
        countryService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
