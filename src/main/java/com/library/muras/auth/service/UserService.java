package com.library.muras.auth.service;

import com.library.muras.auth.dto.request.RegisterRequest;
import com.library.muras.auth.dto.response.UserResponse;

public interface UserService {
    UserResponse createUser(RegisterRequest request);
}
