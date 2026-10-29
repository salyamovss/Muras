package com.library.muras.auth.service;

import com.library.muras.auth.request.RegisterRequest;
import com.library.muras.auth.response.UserResponse;

public interface UserService {
    UserResponse createUser(RegisterRequest request);
}
