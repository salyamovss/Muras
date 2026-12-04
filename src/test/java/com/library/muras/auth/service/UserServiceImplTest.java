package com.library.muras.auth.service;

import com.library.muras.auth.dal.dto.request.ChangePasswordRequest;
import com.library.muras.auth.dal.dto.request.RegisterRequest;
import com.library.muras.auth.dal.dto.request.UpdateAccessRequest;
import com.library.muras.auth.dal.dto.request.UpdateProfileRequest;
import com.library.muras.auth.dal.dto.response.UserResponse;
import com.library.muras.auth.dal.entity.User;
import com.library.muras.auth.dal.enums.Permission;
import com.library.muras.auth.dal.enums.Role;
import com.library.muras.auth.dal.repository.UserRepository;
import com.library.muras.auth.service.impl.CurrentUserService;
import com.library.muras.auth.service.impl.UserServiceImpl;
import com.library.muras.catalog.exception.BadRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserServiceImplTest {

    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock CurrentUserService currentUserService;
    @Mock RefreshTokenService refreshTokenService;
    @InjectMocks UserServiceImpl service;

    private User superAdmin;

    @BeforeEach
    void setUp() {
        superAdmin = user(Role.SUPERADMIN, Permission.defaultsFor(Role.SUPERADMIN));
        when(currentUserService.getCurrentUser()).thenReturn(superAdmin);
        when(passwordEncoder.encode(any())).thenReturn("hash");
        when(userRepository.findByUsernameIgnoreCase(any())).thenReturn(Optional.empty());
        when(userRepository.findByEmailIgnoreCase(any())).thenReturn(Optional.empty());
    }

    private User user(Role role, Set<Permission> permissions) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setUsername(role.name().toLowerCase());
        user.setRole(role);
        Set<Permission> copy = EnumSet.noneOf(Permission.class);
        copy.addAll(permissions);
        user.setPermissions(copy);
        return user;
    }

    private RegisterRequest register(Role role, Set<Permission> permissions) {
        return new RegisterRequest("Aibek", "password1", " Айбек Токтогулов ", "Aibek@Muras.kg", role, permissions);
    }

    @Test
    void newAdminGetsDefaultPermissions() {
        UserResponse response = service.createUser(register(Role.ADMIN, null));

        assertThat(response.username()).isEqualTo("aibek");
        assertThat(response.fullName()).isEqualTo("Айбек Токтогулов");
        assertThat(response.email()).isEqualTo("aibek@muras.kg");
        assertThat(response.permissions()).containsExactlyInAnyOrder(
                Permission.MATERIAL_EDIT, Permission.MATERIAL_SUBMIT, Permission.REQUEST_HISTORY_VIEW);
        verify(userRepository).saveAndFlush(any());
    }

    @Test
    void permissionsFromRequestAreUsedAsIs() {
        UserResponse response = service.createUser(register(Role.ADMIN, Set.of(Permission.MATERIAL_EDIT)));

        assertThat(response.permissions()).containsExactly(Permission.MATERIAL_EDIT);
    }

    @Test
    void emailMustBeUnique() {
        User other = user(Role.ADMIN, Set.of());
        when(userRepository.findByEmailIgnoreCase("aibek@muras.kg")).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> service.createUser(register(Role.ADMIN, null)))
                .isInstanceOf(BadRequestException.class);
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void userCanKeepOwnEmail() {
        User admin = user(Role.ADMIN, Set.of());
        when(userRepository.findById(admin.getId())).thenReturn(Optional.of(admin));
        when(userRepository.findByEmailIgnoreCase("aibek@muras.kg")).thenReturn(Optional.of(admin));

        UserResponse response = service.updateProfile(admin.getId(), new UpdateProfileRequest("Айбек", "aibek@muras.kg"));

        assertThat(response.fullName()).isEqualTo("Айбек");
    }

    @Test
    void adminManagerCannotCreateSuperadmin() {
        when(currentUserService.getCurrentUser()).thenReturn(user(Role.ADMIN, Set.of(Permission.USER_MANAGE)));

        assertThatThrownBy(() -> service.createUser(register(Role.SUPERADMIN, null)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void adminManagerCannotChangeSuperadmin() {
        when(currentUserService.getCurrentUser()).thenReturn(user(Role.ADMIN, Set.of(Permission.USER_MANAGE)));
        when(userRepository.findById(superAdmin.getId())).thenReturn(Optional.of(superAdmin));

        assertThatThrownBy(() -> service.setPassword(superAdmin.getId(), "password1"))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.updateAccess(superAdmin.getId(),
                new UpdateAccessRequest(Role.ADMIN, Set.of())))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void adminManagerCanChangeAdminPermissions() {
        when(currentUserService.getCurrentUser()).thenReturn(user(Role.ADMIN, Set.of(Permission.USER_MANAGE)));
        User admin = user(Role.ADMIN, Permission.defaultsFor(Role.ADMIN));
        when(userRepository.findById(admin.getId())).thenReturn(Optional.of(admin));

        UserResponse response = service.updateAccess(admin.getId(),
                new UpdateAccessRequest(Role.ADMIN, Set.of(Permission.MATERIAL_EDIT)));

        assertThat(response.permissions()).containsExactly(Permission.MATERIAL_EDIT);
    }

    @Test
    void lastSuperadminKeepsUserManagement() {
        when(userRepository.findById(superAdmin.getId())).thenReturn(Optional.of(superAdmin));
        when(userRepository.countByRoleAndEnabledTrue(Role.SUPERADMIN)).thenReturn(2L);
        when(userRepository.countActiveWithPermission(Role.SUPERADMIN, Permission.USER_MANAGE)).thenReturn(1L);

        assertThatThrownBy(() -> service.updateAccess(superAdmin.getId(),
                new UpdateAccessRequest(Role.SUPERADMIN, Set.of(Permission.MATERIAL_EDIT))))
                .isInstanceOf(BadRequestException.class);
        assertThat(superAdmin.getPermissions()).contains(Permission.USER_MANAGE);
    }

    @Test
    void userManagementCanMoveToAnotherSuperadmin() {
        when(userRepository.findById(superAdmin.getId())).thenReturn(Optional.of(superAdmin));
        when(userRepository.countActiveWithPermission(Role.SUPERADMIN, Permission.USER_MANAGE)).thenReturn(2L);

        UserResponse response = service.updateAccess(superAdmin.getId(),
                new UpdateAccessRequest(Role.SUPERADMIN, Set.of()));

        assertThat(response.permissions()).isEmpty();
    }

    @Test
    void lastSuperadminCannotBeDemoted() {
        when(userRepository.findById(superAdmin.getId())).thenReturn(Optional.of(superAdmin));
        when(userRepository.countByRoleAndEnabledTrue(Role.SUPERADMIN)).thenReturn(1L);

        assertThatThrownBy(() -> service.updateAccess(superAdmin.getId(),
                new UpdateAccessRequest(Role.ADMIN, Permission.defaultsFor(Role.ADMIN))))
                .isInstanceOf(BadRequestException.class);
        assertThat(superAdmin.getRole()).isEqualTo(Role.SUPERADMIN);
    }

    @Test
    void adminManagerCannotGrantSuperadminSections() {
        when(currentUserService.getCurrentUser()).thenReturn(user(Role.ADMIN, Set.of(Permission.USER_MANAGE)));
        User admin = user(Role.ADMIN, Permission.defaultsFor(Role.ADMIN));
        when(userRepository.findById(admin.getId())).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> service.updateAccess(admin.getId(),
                new UpdateAccessRequest(Role.ADMIN, Set.of(Permission.MATERIAL_EDIT, Permission.STORAGE_VIEW))))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.createUser(register(Role.ADMIN, Set.of(Permission.DICTIONARY_MANAGE))))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(admin.getPermissions()).doesNotContain(Permission.STORAGE_VIEW);
    }

    @Test
    void adminManagerKeepsSectionsGrantedBySuperadmin() {
        when(currentUserService.getCurrentUser()).thenReturn(user(Role.ADMIN, Set.of(Permission.USER_MANAGE)));
        User admin = user(Role.ADMIN, Set.of(Permission.MATERIAL_EDIT, Permission.DICTIONARY_MANAGE));
        when(userRepository.findById(admin.getId())).thenReturn(Optional.of(admin));

        UserResponse response = service.updateAccess(admin.getId(),
                new UpdateAccessRequest(Role.ADMIN, Set.of(Permission.MATERIAL_SUBMIT, Permission.DICTIONARY_MANAGE)));

        assertThat(response.permissions())
                .containsExactlyInAnyOrder(Permission.MATERIAL_SUBMIT, Permission.DICTIONARY_MANAGE);
    }

    @Test
    void superadminGrantsSuperadminSectionsToAdmin() {
        User admin = user(Role.ADMIN, Permission.defaultsFor(Role.ADMIN));
        when(userRepository.findById(admin.getId())).thenReturn(Optional.of(admin));

        UserResponse response = service.updateAccess(admin.getId(),
                new UpdateAccessRequest(Role.ADMIN, Set.of(Permission.MATERIAL_EDIT, Permission.RECOMMENDATION_MANAGE)));

        assertThat(response.permissions())
                .containsExactlyInAnyOrder(Permission.MATERIAL_EDIT, Permission.RECOMMENDATION_MANAGE);
    }

    @Test
    void wrongCurrentPasswordIsRejected() {
        superAdmin.setPassword("old-hash");
        when(userRepository.findById(superAdmin.getId())).thenReturn(Optional.of(superAdmin));
        when(passwordEncoder.matches("wrong", "old-hash")).thenReturn(false);

        assertThatThrownBy(() -> service.changeOwnPassword(new ChangePasswordRequest("wrong", "newpassword")))
                .isInstanceOf(BadRequestException.class);
        verify(refreshTokenService, never()).revokeAllForUser(any());
    }

    @Test
    void passwordChangeClosesOtherSessions() {
        superAdmin.setPassword("old-hash");
        when(userRepository.findById(superAdmin.getId())).thenReturn(Optional.of(superAdmin));
        when(passwordEncoder.matches("current", "old-hash")).thenReturn(true);

        service.changeOwnPassword(new ChangePasswordRequest("current", "newpassword"));

        assertThat(superAdmin.getPassword()).isEqualTo("hash");
        verify(refreshTokenService).revokeAllForUser(superAdmin.getId());
        verify(refreshTokenService).issue(any());
    }

    @Test
    void ownProfileUpdatesNameAndEmail() {
        when(userRepository.findById(superAdmin.getId())).thenReturn(Optional.of(superAdmin));

        UserResponse response = service.updateOwnProfile(new UpdateProfileRequest(" Айгине ", "New@Muras.kg"));

        assertThat(response.fullName()).isEqualTo("Айгине");
        assertThat(response.email()).isEqualTo("new@muras.kg");
    }
}
