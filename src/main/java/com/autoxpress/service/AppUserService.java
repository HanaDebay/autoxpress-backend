package com.autoxpress.service;

import com.autoxpress.dto.AppUserResponse;
import com.autoxpress.dto.UserRequest;
import com.autoxpress.dto.UserUpdateRequest;
import com.autoxpress.entity.AppUser;
import com.autoxpress.entity.Role;
import com.autoxpress.exception.BusinessRuleException;
import com.autoxpress.exception.DuplicateResourceException;
import com.autoxpress.exception.ResourceNotFoundException;
import com.autoxpress.repository.AppUserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

// Managing the people who can sign in. Passwords are only ever stored as BCrypt hashes.
@Service
@Transactional(readOnly = true)
public class AppUserService {

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;

    public AppUserService(AppUserRepository appUserRepository, PasswordEncoder passwordEncoder) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<AppUserResponse> getAllUsers() {
        List<AppUserResponse> responses = new ArrayList<>();
        for (AppUser user : appUserRepository.findAll(Sort.by("username"))) {
            responses.add(new AppUserResponse(user));
        }
        return responses;
    }

    @Transactional
    public AppUserResponse createUser(UserRequest request) {
        // Usernames are stored in lower case, so "Grace" and "grace" are the same person
        String username = request.getUsername().trim().toLowerCase();
        if (appUserRepository.existsByUsername(username)) {
            throw new DuplicateResourceException("A user named '" + username + "' already exists");
        }

        AppUser user = new AppUser();
        user.setUsername(username);
        user.setFullName(request.getFullName().trim());
        user.setRole(request.getRole());
        // Only the hash is stored. The password itself is never saved or logged.
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        return new AppUserResponse(appUserRepository.save(user));
    }

    // actingUsername is the administrator who is making the change
    @Transactional
    public AppUserResponse updateUser(Long id, UserUpdateRequest request, String actingUsername) {
        AppUser user = findUserOrThrow(id);
        boolean roleChanges = user.getRole() != request.getRole();

        if (roleChanges && user.getUsername().equalsIgnoreCase(actingUsername)) {
            throw new BusinessRuleException("You cannot change your own role");
        }
        // Demoting an active administrator must leave at least one active administrator
        boolean demotingAnAdmin = user.getRole() == Role.ADMIN && request.getRole() != Role.ADMIN;
        if (demotingAnAdmin && user.isActive()) {
            requireAnotherActiveAdmin();
        }

        user.setFullName(request.getFullName().trim());
        user.setRole(request.getRole());
        return new AppUserResponse(appUserRepository.save(user));
    }

    @Transactional
    public void deactivateUser(Long id, String actingUsername) {
        AppUser user = findUserOrThrow(id);

        if (user.getUsername().equalsIgnoreCase(actingUsername)) {
            throw new BusinessRuleException("You cannot deactivate your own account");
        }
        if (user.isActive() && user.getRole() == Role.ADMIN) {
            requireAnotherActiveAdmin();
        }

        user.setActive(false);
        appUserRepository.save(user);
    }

    @Transactional
    public void activateUser(Long id) {
        AppUser user = findUserOrThrow(id);
        user.setActive(true);
        appUserRepository.save(user);
    }

    // An administrator sets a new password for someone who forgot theirs
    @Transactional
    public void resetPassword(Long id, String newPassword) {
        AppUser user = findUserOrThrow(id);
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        appUserRepository.save(user);
    }

    // A user changes his own password: the current one must be typed correctly first
    @Transactional
    public void changeOwnPassword(String username, String currentPassword, String newPassword) {
        AppUser user = appUserRepository.findByUsername(username.trim().toLowerCase())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        // matches() hashes the typed password and compares it with the stored hash
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new BusinessRuleException("Your current password is incorrect");
        }
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw new BusinessRuleException("The new password must be different from the current one");
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        appUserRepository.save(user);
    }

    private AppUser findUserOrThrow(Long id) {
        return appUserRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    // Called BEFORE an active administrator is deactivated or demoted:
    // he is still counted, so more than one must exist
    private void requireAnotherActiveAdmin() {
        if (appUserRepository.countByRoleAndActive(Role.ADMIN, true) <= 1) {
            throw new BusinessRuleException("At least one active administrator is required");
        }
    }
}