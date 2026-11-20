package com.library.muras.auth.service;

import com.library.muras.auth.dal.enums.Role;
import com.library.muras.auth.dal.dto.request.RegisterRequest;
import com.library.muras.auth.dal.dto.response.UserResponse;

import java.util.List;
import java.util.UUID;

public interface UserService {
    UserResponse createUser(RegisterRequest request);

    List<UserResponse> getAll();

    UserResponse getCurrent();

    UserResponse updateRole(UUID id, Role role);

    UserResponse setEnabled(UUID id, boolean enabled);

    void setPassword(UUID id, String rawPassword);
}