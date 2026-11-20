package com.library.muras.auth.controller;

import com.library.muras.auth.dal.dto.request.SetPasswordRequest;
import com.library.muras.auth.dal.dto.request.UpdateEnabledRequest;
import com.library.muras.auth.dal.dto.request.UpdateRoleRequest;
import com.library.muras.auth.dal.dto.response.UserResponse;
import com.library.muras.auth.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/users")
public class UserController {

    private final UserService userService;

    @GetMapping
    public List<UserResponse> getAll() {
        return userService.getAll();
    }

    @PatchMapping("/{id}/role")
    public UserResponse updateRole(@PathVariable UUID id, @Valid @RequestBody UpdateRoleRequest request) {
        return userService.updateRole(id, request.role());
    }

    @PatchMapping("/{id}/enabled")
    public UserResponse setEnabled(@PathVariable UUID id, @Valid @RequestBody UpdateEnabledRequest request) {
        return userService.setEnabled(id, request.enabled());
    }

    @PatchMapping("/{id}/password")
    public ResponseEntity<Void> setPassword(@PathVariable UUID id, @Valid @RequestBody SetPasswordRequest request) {
        userService.setPassword(id, request.password());
        return ResponseEntity.noContent().build();
    }
}