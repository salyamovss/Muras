package com.library.muras.auth.controller;

import com.library.muras.common.config.jwt.JwtService;
import com.library.muras.auth.dal.dto.request.ChangePasswordRequest;
import com.library.muras.auth.dal.dto.request.LoginRequest;
import com.library.muras.auth.dal.dto.request.RefreshRequest;
import com.library.muras.auth.dal.dto.request.RegisterRequest;
import com.library.muras.auth.dal.dto.request.UpdateProfileRequest;
import com.library.muras.auth.dal.dto.response.RefreshResponse;
import com.library.muras.auth.dal.dto.response.UserResponse;
import com.library.muras.common.security.UserDetailsImpl;
import com.library.muras.auth.service.LoginAttemptService;
import com.library.muras.auth.service.RefreshTokenService;
import com.library.muras.auth.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final UserService userService;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final LoginAttemptService loginAttemptService;

    @PostMapping("/login")
    public ResponseEntity<RefreshResponse> login(@Valid @RequestBody LoginRequest request) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        } catch (BadCredentialsException e) {
            loginAttemptService.recordFailure(request.username());
            throw e;
        }
        loginAttemptService.recordSuccess(request.username());

        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();
        String refreshToken = refreshTokenService.createRefreshToken(userDetails.getId());
        String accessToken = jwtService.generateToken(authentication);
        return ResponseEntity.ok(new RefreshResponse(accessToken, refreshToken));
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        UserResponse user = userService.createUser(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(user);
    }

    @PostMapping("/refresh")
    public RefreshResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return refreshTokenService.rotate(request.refreshToken());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshRequest request) {
        refreshTokenService.revokeRefreshToken(request.refreshToken());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public UserResponse me() {
        return userService.getCurrent();
    }

    @PatchMapping("/me")
    public UserResponse updateMe(@Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateOwnProfile(request);
    }

    @PostMapping("/me/password")
    public RefreshResponse changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        return userService.changeOwnPassword(request);
    }
}