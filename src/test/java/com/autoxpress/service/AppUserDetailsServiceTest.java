package com.autoxpress.service;

import com.autoxpress.entity.AppUser;
import com.autoxpress.entity.Role;
import com.autoxpress.repository.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppUserDetailsServiceTest {

    @Mock
    private AppUserRepository appUserRepository;

    @InjectMocks
    private AppUserDetailsService appUserDetailsService;

    @Test
    void loadUserByUsername_returnsTheUserWithHisRole() {
        when(appUserRepository.findByUsername("admin"))
                .thenReturn(Optional.of(createUser("admin", Role.ADMIN, true)));

        UserDetails details = appUserDetailsService.loadUserByUsername("admin");

        assertEquals("admin", details.getUsername());
        assertEquals("$2a$10$hash", details.getPassword());
        // roles("ADMIN") becomes the authority ROLE_ADMIN
        assertEquals("ROLE_ADMIN", details.getAuthorities().iterator().next().getAuthority());
        assertTrue(details.isEnabled());
    }

    @Test
    void loadUserByUsername_ignoresCapitalsAndSpaces() {
        when(appUserRepository.findByUsername("grace"))
                .thenReturn(Optional.of(createUser("grace", Role.STAFF, true)));

        UserDetails details = appUserDetailsService.loadUserByUsername("  Grace ");

        assertEquals("grace", details.getUsername());
        assertEquals("ROLE_STAFF", details.getAuthorities().iterator().next().getAuthority());
    }

    @Test
    void loadUserByUsername_whenTheUserIsDeactivated_returnsADisabledUser() {
        when(appUserRepository.findByUsername("grace"))
                .thenReturn(Optional.of(createUser("grace", Role.STAFF, false)));

        assertFalse(appUserDetailsService.loadUserByUsername("grace").isEnabled());
    }

    @Test
    void loadUserByUsername_whenTheUserDoesNotExist_throws() {
        when(appUserRepository.findByUsername("nobody")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class,
                () -> appUserDetailsService.loadUserByUsername("nobody"));
    }

    private AppUser createUser(String username, Role role, boolean active) {
        AppUser user = new AppUser();
        user.setUsername(username);
        user.setPasswordHash("$2a$10$hash");
        user.setFullName("Test User");
        user.setRole(role);
        user.setActive(active);
        return user;
    }
}