package com.library.muras.auth.service.impl;

import com.library.muras.auth.entity.User;
import com.library.muras.auth.enums.Role;
import com.library.muras.auth.repository.UserRepository;
import com.library.muras.auth.dto.request.RegisterRequest;
import com.library.muras.auth.dto.response.UserResponse;
import com.library.muras.auth.service.UserService;
import com.library.muras.common.exception.BadRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public UserResponse createUser(RegisterRequest request){
        Optional<User> user1 = userRepository.findByUsername(request.username());
        if(user1.isPresent()){ throw new BadRequestException("Username already taken");}
        String encoded = passwordEncoder.encode(request.password());
        User user =  new User();
        user.setUsername(request.username());
        user.setPassword(encoded);
        user.setEmail(request.email());
        user.setRole(Role.ADMIN);
        userRepository.save(user);
        return new UserResponse(user.getId(), user.getUsername(), user.getEmail(), user.getRole());
    }
}