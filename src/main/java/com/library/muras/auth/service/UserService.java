package com.library.muras.auth.service;

import com.library.muras.auth.dal.dto.request.ChangePasswordRequest;
import com.library.muras.auth.dal.dto.request.RegisterRequest;
import com.library.muras.auth.dal.dto.request.UpdateAccessRequest;
import com.library.muras.auth.dal.dto.request.UpdateProfileRequest;
import com.library.muras.auth.dal.dto.response.RefreshResponse;
import com.library.muras.auth.dal.dto.response.UserResponse;

import java.util.List;
import java.util.UUID;

public interface UserService {
    UserResponse createUser(RegisterRequest request);

    List<UserResponse> getAll();

    UserResponse getById(UUID id);

    UserResponse getCurrent();

    UserResponse updateOwnProfile(UpdateProfileRequest request);

    RefreshResponse changeOwnPassword(ChangePasswordRequest request);

    UserResponse updateProfile(UUID id, UpdateProfileRequest request);

    UserResponse updateAccess(UUID id, UpdateAccessRequest request);

    UserResponse setEnabled(UUID id, boolean enabled);

    void setPassword(UUID id, String rawPassword);
}
