package com.library.muras.auth.service.impl;

import com.library.muras.auth.dal.dto.request.ChangePasswordRequest;
import com.library.muras.auth.dal.dto.request.RegisterRequest;
import com.library.muras.auth.dal.dto.request.UpdateAccessRequest;
import com.library.muras.auth.dal.dto.request.UpdateProfileRequest;
import com.library.muras.auth.dal.dto.response.RefreshResponse;
import com.library.muras.auth.dal.dto.response.UserResponse;
import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.dal.enums.Permission;
import com.library.muras.auth.dal.enums.Role;
import com.library.muras.auth.dal.repository.UserRepository;
import com.library.muras.auth.service.RefreshTokenService;
import com.library.muras.auth.service.UserService;
import com.library.muras.catalog.exception.BadRequestException;
import com.library.muras.catalog.exception.ErrorCode;
import com.library.muras.catalog.exception.NotFoundException;
import com.library.muras.common.security.UserDetailsImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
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
        User manager = currentUserService.getCurrentUser();
        if (request.role() == Role.SUPERADMIN && manager.getRole() != Role.SUPERADMIN) {
            throw new AccessDeniedException("Only superadmin can create superadmins");
        }

        String username = request.username().trim().toLowerCase(Locale.ROOT);
        if (userRepository.findByUsernameIgnoreCase(username).isPresent()) {
            throw new BadRequestException(ErrorCode.USERNAME_TAKEN, "Username already taken");
        }
        String email = normalizeEmail(request.email());
        checkEmailFree(email, null);

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setRole(request.role());
        Set<Permission> permissions = request.permissions() == null
                ? Permission.defaultsFor(request.role())
                : copyOf(request.permissions());
        ensureCanGrant(manager, EnumSet.noneOf(Permission.class), permissions);
        user.setPermissions(permissions);
        user.setCreatedBy(manager.getId());

        try {
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new BadRequestException(ErrorCode.USERNAME_OR_EMAIL_TAKEN, "Username or email already taken");
        }
        return toResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getAll() {
        return userRepository.findAllByOrderByCreatedAtAsc().stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getById(UUID id) {
        return toResponse(findUser(id));
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getCurrent() {
        return toResponse(currentUserService.getCurrentUser());
    }

    @Override
    @Transactional
    public UserResponse updateOwnProfile(UpdateProfileRequest request) {
        User user = findUser(currentUserService.getCurrentUser().getId());
        String email = normalizeEmail(request.email());
        checkEmailFree(email, user.getId());
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        return toResponse(user);
    }

    // после смены пароля закрываем все сессии и выдаём новые токены текущей
    @Override
    @Transactional
    public RefreshResponse changeOwnPassword(ChangePasswordRequest request) {
        User user = findUser(currentUserService.getCurrentUser().getId());
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new BadRequestException(ErrorCode.WRONG_PASSWORD, "Current password is wrong");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        refreshTokenService.revokeAllForUser(user.getId());
        return refreshTokenService.issue(new UserDetailsImpl(user));
    }

    @Override
    @Transactional
    public UserResponse updateProfile(UUID id, UpdateProfileRequest request) {
        User user = findManageable(id);
        String email = normalizeEmail(request.email());
        checkEmailFree(email, user.getId());
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        return toResponse(user);
    }

    @Override
    @Transactional
    public UserResponse updateAccess(UUID id, UpdateAccessRequest request) {
        User user = findManageable(id);
        User manager = currentUserService.getCurrentUser();
        if (request.role() == Role.SUPERADMIN && manager.getRole() != Role.SUPERADMIN) {
            throw new AccessDeniedException("Only superadmin can grant the superadmin role");
        }

        Set<Permission> permissions = copyOf(request.permissions());
        ensureCanGrant(manager, user.getPermissions(), permissions);
        boolean staysSuperAdmin = request.role() == Role.SUPERADMIN;
        if (!staysSuperAdmin) {
            ensureNotLastSuperAdmin(user);
        }
        if (!staysSuperAdmin || !permissions.contains(Permission.USER_MANAGE)) {
            ensureNotLastUserManager(user);
        }

        user.setRole(request.role());
        user.setPermissions(permissions);
        return toResponse(user);
    }

    @Override
    @Transactional
    public UserResponse setEnabled(UUID id, boolean enabled) {
        User user = findManageable(id);
        if (!enabled) {
            ensureNotLastSuperAdmin(user);
            ensureNotLastUserManager(user);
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
        User user = findManageable(id);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setFailedAttempts(0);
        user.setLockedUntil(null);
        refreshTokenService.revokeAllForUser(id);
    }

    private User findUser(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.USER_NOT_FOUND, "User Not Found: " + id));
    }

    // админ с правом управления пользователями работает только с админами
    private User findManageable(UUID id) {
        User user = findUser(id);
        User manager = currentUserService.getCurrentUser();
        if (user.getRole() == Role.SUPERADMIN && manager.getRole() != Role.SUPERADMIN) {
            throw new AccessDeniedException("Only superadmin can change superadmins");
        }
        return user;
    }

    // админ с правом управления пользователями не может выдавать или снимать доступ к разделам суперадмина
    private void ensureCanGrant(User manager, Set<Permission> before, Set<Permission> after) {
        if (manager.getRole() == Role.SUPERADMIN) {
            return;
        }
        for (Permission permission : Permission.values()) {
            if (permission.isElevated() && before.contains(permission) != after.contains(permission)) {
                throw new AccessDeniedException("Only superadmin can change access to " + permission);
            }
        }
    }

    private void ensureNotLastSuperAdmin(User user) {
        if (user.getRole() == Role.SUPERADMIN && user.isEnabled()
                && userRepository.countByRoleAndEnabledTrue(Role.SUPERADMIN) <= 1) {
            throw new BadRequestException(ErrorCode.LAST_SUPERADMIN, "Cannot remove the last active SUPERADMIN");
        }
    }

    private void ensureNotLastUserManager(User user) {
        if (user.getRole() == Role.SUPERADMIN && user.isEnabled() && user.hasPermission(Permission.USER_MANAGE)
                && userRepository.countActiveWithPermission(Role.SUPERADMIN, Permission.USER_MANAGE) <= 1) {
            throw new BadRequestException(ErrorCode.LAST_USER_MANAGER,
                    "At least one active SUPERADMIN must keep user management");
        }
    }

    private void checkEmailFree(String email, UUID ownerId) {
        userRepository.findByEmailIgnoreCase(email)
                .filter(other -> !other.getId().equals(ownerId))
                .ifPresent(other -> {
                    throw new BadRequestException(ErrorCode.EMAIL_TAKEN, "Email already used by another user");
                });
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private Set<Permission> copyOf(Set<Permission> permissions) {
        return permissions.isEmpty() ? EnumSet.noneOf(Permission.class) : EnumSet.copyOf(permissions);
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                copyOf(user.getPermissions()),
                user.isEnabled(),
                user.getCreatedAt()
        );
    }
}
