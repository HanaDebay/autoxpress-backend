package com.autoxpress.config;

import com.autoxpress.entity.AppUser;
import com.autoxpress.entity.Role;
import com.autoxpress.repository.AppUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// Runs once at startup. When there is no user at all, it creates the first administrator.
// The password comes from the ADMIN_PASSWORD environment variable, never from the source code.
@Component
public class AdminInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);
    private static final int MINIMUM_PASSWORD_LENGTH = 8;

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminUsername;
    private final String adminPassword;

    public AdminInitializer(AppUserRepository appUserRepository,
                            PasswordEncoder passwordEncoder,
                            @Value("${autoxpress.admin.username:admin}") String adminUsername,
                            @Value("${autoxpress.admin.password:}") String adminPassword) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        // Only the very first start: once any user exists, nothing happens
        if (appUserRepository.count() > 0) {
            return;
        }

        if (adminPassword == null || adminPassword.length() < MINIMUM_PASSWORD_LENGTH) {
            log.warn("No user exists yet and no valid ADMIN_PASSWORD was given (at least {} characters). "
                    + "Nobody can sign in until you set it and restart the application.", MINIMUM_PASSWORD_LENGTH);
            return;
        }

        AppUser admin = new AppUser();
        admin.setUsername(adminUsername.trim().toLowerCase());
        admin.setFullName("Administrator");
        admin.setRole(Role.ADMIN);
        // Only the hash is stored. The password itself is never logged or saved.
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        appUserRepository.save(admin);

        log.info("The first administrator '{}' was created.", admin.getUsername());
    }
}