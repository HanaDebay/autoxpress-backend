package com.autoxpress.repository;

import com.autoxpress.entity.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByUsername(String username);

    boolean existsByUsername(String username);

    // How many users have this role and this active flag (used to protect the last administrator)
    long countByRoleAndActive(com.autoxpress.entity.Role role, boolean active);
}