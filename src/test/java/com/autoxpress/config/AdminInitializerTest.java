package com.autoxpress.config;

import com.autoxpress.entity.AppUser;
import com.autoxpress.entity.Role;
import com.autoxpress.repository.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminInitializerTest {

    @Mock
    private AppUserRepository appUserRepository;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Test
    void run_whenNoUserExists_createsTheAdminWithAHashedPassword() {
        when(appUserRepository.count()).thenReturn(0L);
        AdminInitializer initializer = new AdminInitializer(appUserRepository, passwordEncoder, "Admin", "Secret123");

        initializer.run(null);

        ArgumentCaptor<AppUser> captor = ArgumentCaptor.forClass(AppUser.class);
        verify(appUserRepository).save(captor.capture());
        AppUser admin = captor.getValue();

        assertEquals("admin", admin.getUsername());          // stored in lower case
        assertEquals(Role.ADMIN, admin.getRole());
        assertTrue(admin.isActive());
        // The password itself is never stored, only a BCrypt hash that still matches it
        assertNotEquals("Secret123", admin.getPasswordHash());
        assertTrue(passwordEncoder.matches("Secret123", admin.getPasswordHash()));
    }

    @Test
    void run_whenUsersAlreadyExist_doesNothing() {
        when(appUserRepository.count()).thenReturn(3L);
        AdminInitializer initializer = new AdminInitializer(appUserRepository, passwordEncoder, "admin", "Secret123");

        initializer.run(null);

        verify(appUserRepository, never()).save(any(AppUser.class));
    }

    @Test
    void run_withoutAPassword_createsNobody() {
        when(appUserRepository.count()).thenReturn(0L);
        AdminInitializer initializer = new AdminInitializer(appUserRepository, passwordEncoder, "admin", "");

        initializer.run(null);

        verify(appUserRepository, never()).save(any(AppUser.class));
    }

    @Test
    void run_withATooShortPassword_createsNobody() {
        when(appUserRepository.count()).thenReturn(0L);
        AdminInitializer initializer = new AdminInitializer(appUserRepository, passwordEncoder, "admin", "short");

        initializer.run(null);

        verify(appUserRepository, never()).save(any(AppUser.class));
    }
}