package com.library.muras.catalog.controllers;

import com.library.muras.catalog.dto.requests.CategoryCreateRequest;
import com.library.muras.catalog.dto.requests.MaterialFilterRequest;
import com.library.muras.catalog.dto.response.CategoryResponse;
import com.library.muras.catalog.service.CategoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
public class CategoryController {
    private final CategoryService categoryService;

    @PostMapping
    public ResponseEntity<CategoryResponse> createCategory(@Valid @RequestBody CategoryCreateRequest request){
        CategoryResponse saved = categoryService.createCategory(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }
    @GetMapping("/{id}")
    public ResponseEntity<CategoryResponse> getCategoryById(@PathVariable("id") UUID categoryId){
        CategoryResponse response = categoryService.getCategoryById(categoryId);
        return ResponseEntity.ok(response);
    }
    @GetMapping
    public ResponseEntity<Page<CategoryResponse>> getCategories(@ModelAttribute MaterialFilterRequest request,
                                                                @RequestParam(defaultValue = "0") int page,
                                                                @RequestParam(defaultValue = "10") int size){
        Page<CategoryResponse> pages = categoryService.getCategories(page, size);
        return ResponseEntity.ok(pages);
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCategory(@PathVariable("id") UUID categoryId){
        categoryService.deleteCategory(categoryId);
        return ResponseEntity.noContent().build();
    }
}
