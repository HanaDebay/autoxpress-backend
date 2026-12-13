package com.autoxpress.service;

import com.autoxpress.dto.UserRequest;
import com.autoxpress.dto.UserUpdateRequest;
import com.autoxpress.dto.AppUserResponse;
import com.autoxpress.entity.AppUser;
import com.autoxpress.entity.Role;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.DuplicateResourceException;
import com.autoxpress.repository.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppUserServiceTest {

    @Mock
    private AppUserRepository appUserRepository;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private AppUserService appUserService;

    @BeforeEach
    void setUp() {
        appUserService = new AppUserService(appUserRepository, passwordEncoder);
    }

    @Test
    void createUser_storesALowerCaseUsernameAndAHashedPassword() {
        when(appUserRepository.existsByUsername("grace")).thenReturn(false);
        when(appUserRepository.save(any(AppUser.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserRequest request = new UserRequest();
        request.setUsername("  Grace ");
        request.setFullName(" Grace Nabirye ");
        request.setRole(Role.STAFF);
        request.setPassword("Pass12345");

        AppUserResponse response = appUserService.createUser(request);

        ArgumentCaptor<AppUser> captor = ArgumentCaptor.forClass(AppUser.class);
        verify(appUserRepository).save(captor.capture());
        AppUser saved = captor.getValue();

        assertEquals("grace", saved.getUsername());
        assertEquals("Grace Nabirye", saved.getFullName());
        assertEquals(Role.STAFF, saved.getRole());
        // The password itself is never stored, only a hash that still matches it
        assertNotEquals("Pass12345", saved.getPasswordHash());
        assertTrue(passwordEncoder.matches("Pass12345", saved.getPasswordHash()));
        assertEquals("grace", response.getUsername());
    }

    @Test
    void createUser_whenTheUsernameExists_throwsAndSavesNothing() {
        when(appUserRepository.existsByUsername("grace")).thenReturn(true);

        UserRequest request = new UserRequest();
        request.setUsername("Grace");
        request.setFullName("Grace Nabirye");
        request.setRole(Role.STAFF);
        request.setPassword("Pass12345");

        assertThrows(DuplicateResourceException.class, () -> appUserService.createUser(request));
        verify(appUserRepository, never()).save(any(AppUser.class));
    }

    @Test
    void updateUser_changesTheNameAndTheRoleOfAnotherUser() {
        AppUser grace = createUser(2L, "grace", Role.STAFF, true);
        when(appUserRepository.findById(2L)).thenReturn(Optional.of(grace));
        when(appUserRepository.save(any(AppUser.class))).thenAnswer(invocation -> invocation.getArgument(0));

        appUserService.updateUser(2L, createUpdate("Grace N.", Role.ADMIN), "admin");

        assertEquals("Grace N.", grace.getFullName());
        assertEquals(Role.ADMIN, grace.getRole());
    }

    @Test
    void updateUser_changingYourOwnRole_isRefused() {
        AppUser admin = createUser(1L, "admin", Role.ADMIN, true);
        when(appUserRepository.findById(1L)).thenReturn(Optional.of(admin));

        assertThrows(BusinessRuleException.class,
                () -> appUserService.updateUser(1L, createUpdate("Administrator", Role.STAFF), "admin"));

        assertEquals(Role.ADMIN, admin.getRole());
        verify(appUserRepository, never()).save(any(AppUser.class));
    }

    @Test
    void updateUser_demotingTheLastActiveAdmin_isRefused() {
        AppUser lastAdmin = createUser(2L, "boss", Role.ADMIN, true);
        when(appUserRepository.findById(2L)).thenReturn(Optional.of(lastAdmin));
        when(appUserRepository.countByRoleAndActive(Role.ADMIN, true)).thenReturn(1L);

        assertThrows(BusinessRuleException.class,
                () -> appUserService.updateUser(2L, createUpdate("Boss", Role.STAFF), "someoneelse"));

        assertEquals(Role.ADMIN, lastAdmin.getRole());
    }

    @Test
    void deactivateUser_yourOwnAccount_isRefused() {
        AppUser admin = createUser(1L, "admin", Role.ADMIN, true);
        when(appUserRepository.findById(1L)).thenReturn(Optional.of(admin));

        assertThrows(BusinessRuleException.class, () -> appUserService.deactivateUser(1L, "Admin"));

        assertTrue(admin.isActive());
        verify(appUserRepository, never()).save(any(AppUser.class));
    }

    @Test
    void deactivateUser_theLastActiveAdmin_isRefused() {
        AppUser lastAdmin = createUser(2L, "boss", Role.ADMIN, true);
        when(appUserRepository.findById(2L)).thenReturn(Optional.of(lastAdmin));
        when(appUserRepository.countByRoleAndActive(Role.ADMIN, true)).thenReturn(1L);

        assertThrows(BusinessRuleException.class, () -> appUserService.deactivateUser(2L, "someoneelse"));

        assertTrue(lastAdmin.isActive());
    }

    @Test
    void deactivateUser_aStaffMember_works() {
        AppUser grace = createUser(3L, "grace", Role.STAFF, true);
        when(appUserRepository.findById(3L)).thenReturn(Optional.of(grace));

        appUserService.deactivateUser(3L, "admin");

        assertFalse(grace.isActive());
        verify(appUserRepository).save(grace);
    }

    @Test
    void activateUser_enablesTheUserAgain() {
        AppUser grace = createUser(3L, "grace", Role.STAFF, false);
        when(appUserRepository.findById(3L)).thenReturn(Optional.of(grace));

        appUserService.activateUser(3L);

        assertTrue(grace.isActive());
    }

    @Test
    void resetPassword_replacesTheHash() {
        AppUser grace = createUser(3L, "grace", Role.STAFF, true);
        when(appUserRepository.findById(3L)).thenReturn(Optional.of(grace));

        appUserService.resetPassword(3L, "BrandNew123");

        assertTrue(passwordEncoder.matches("BrandNew123", grace.getPasswordHash()));
        assertFalse(passwordEncoder.matches("Pass12345", grace.getPasswordHash()));
    }

    @Test
    void changeOwnPassword_withAWrongCurrentPassword_isRefused() {
        AppUser grace = createUser(3L, "grace", Role.STAFF, true);
        String hashBefore = grace.getPasswordHash();
        when(appUserRepository.findByUsername("grace")).thenReturn(Optional.of(grace));

        assertThrows(BusinessRuleException.class,
                () -> appUserService.changeOwnPassword("grace", "Wrong1234", "NewPass123"));

        assertEquals(hashBefore, grace.getPasswordHash());
        verify(appUserRepository, never()).save(any(AppUser.class));
    }

    @Test
    void changeOwnPassword_withTheCorrectCurrentPassword_changesIt() {
        AppUser grace = createUser(3L, "grace", Role.STAFF, true);
        when(appUserRepository.findByUsername("grace")).thenReturn(Optional.of(grace));

        appUserService.changeOwnPassword("grace", "Pass12345", "NewPass123");

        assertTrue(passwordEncoder.matches("NewPass123", grace.getPasswordHash()));
        verify(appUserRepository).save(grace);
    }

    @Test
    void changeOwnPassword_toTheSamePassword_isRefused() {
        AppUser grace = createUser(3L, "grace", Role.STAFF, true);
        when(appUserRepository.findByUsername("grace")).thenReturn(Optional.of(grace));

        assertThrows(BusinessRuleException.class,
                () -> appUserService.changeOwnPassword("grace", "Pass12345", "Pass12345"));

        verify(appUserRepository, never()).save(any(AppUser.class));
    }

    // Every test user has the password "Pass12345"
    private AppUser createUser(long id, String username, Role role, boolean active) {
        AppUser user = new AppUser();
        ReflectionTestUtils.setField(user, "id", id);
        user.setUsername(username);
        user.setFullName("Test " + username);
        user.setRole(role);
        user.setActive(active);
        user.setPasswordHash(passwordEncoder.encode("Pass12345"));
        return user;
    }

    private UserUpdateRequest createUpdate(String fullName, Role role) {
        UserUpdateRequest request = new UserUpdateRequest();
        request.setFullName(fullName);
        request.setRole(role);
        return request;
    }
}