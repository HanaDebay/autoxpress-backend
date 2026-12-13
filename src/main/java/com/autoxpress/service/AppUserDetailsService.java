package com.autoxpress.service;

import com.autoxpress.entity.AppUser;
import com.autoxpress.repository.AppUserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

// Spring Security calls this when someone signs in: "find me this user".
// It compares the typed password with the stored hash itself; we never touch the password here.
@Service
public class AppUserDetailsService implements UserDetailsService {

    private final AppUserRepository appUserRepository;

    public AppUserDetailsService(AppUserRepository appUserRepository) {
        this.appUserRepository = appUserRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        // Usernames are stored in lower case
        AppUser user = appUserRepository.findByUsername(username.trim().toLowerCase())
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        return org.springframework.security.core.userdetails.User
                .withUsername(user.getUsername())
                .password(user.getPasswordHash())
                // roles("ADMIN") becomes the authority ROLE_ADMIN, which hasRole("ADMIN") checks
                .roles(user.getRole().name())
                .disabled(!user.isActive())
                .build();
    }
}