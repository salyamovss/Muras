package com.library.muras.auth.service.impl;

import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.dal.enums.Role;
import com.library.muras.auth.dal.repository.UserRepository;
import com.library.muras.auth.dal.dto.request.RegisterRequest;
import com.library.muras.auth.dal.dto.response.UserResponse;
import com.library.muras.auth.service.RefreshTokenService;
import com.library.muras.auth.service.UserService;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserService currentUserService;
    private final RefreshTokenService refreshTokenService;

    @Override
    @Transactional
    public UserResponse createUser(RegisterRequest request) {
        String username = request.username().trim().toLowerCase();
        if (userRepository.findByUsernameIgnoreCase(username).isPresent()) {
            throw new BadRequestException("Username already taken");
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        user.setCreatedBy(currentUserService.getCurrentUser().getId());

        try {
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new BadRequestException("Username already taken");
        }
        return toResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getAll() {
        return userRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getCurrent() {
        return toResponse(currentUserService.getCurrentUser());
    }

    @Override
    @Transactional
    public UserResponse updateRole(UUID id, Role role) {
        User user = findUser(id);
        if (role != Role.SUPERADMIN) {
            ensureNotLastSuperAdmin(user);
        }
        user.setRole(role);
        refreshTokenService.revokeAllForUser(id);
        return toResponse(user);
    }

    @Override
    @Transactional
    public UserResponse setEnabled(UUID id, boolean enabled) {
        User user = findUser(id);
        if (!enabled) {
            ensureNotLastSuperAdmin(user);
            refreshTokenService.revokeAllForUser(id);
        } else {
            user.setFailedAttempts(0);
            user.setLockedUntil(null);
        }
        user.setEnabled(enabled);
        return toResponse(user);
    }

    @Override
    @Transactional
    public void setPassword(UUID id, String rawPassword) {
        User user = findUser(id);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        refreshTokenService.revokeAllForUser(id);
    }

    private User findUser(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User Not Found: " + id));
    }

    private void ensureNotLastSuperAdmin(User user) {
        if (user.getRole() == Role.SUPERADMIN && user.isEnabled()
                && userRepository.countByRoleAndEnabledTrue(Role.SUPERADMIN) <= 1) {
            throw new BadRequestException("Cannot remove the last active SUPERADMIN");
        }
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getRole(),
                user.isEnabled(),
                user.getCreatedAt()
        );
    }
}