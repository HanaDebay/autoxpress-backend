package com.autoxpress.dto;

import com.autoxpress.entity.AppUser;
import com.autoxpress.entity.Role;

import java.time.LocalDateTime;

// What the Users page may show. There is deliberately no password hash here.
public class AppUserResponse {

    private final Long id;
    private final String username;
    private final String fullName;
    private final Role role;
    private final boolean active;
    private final LocalDateTime createdDate;

    public AppUserResponse(AppUser user) {
        this.id = user.getId();
        this.username = user.getUsername();
        this.fullName = user.getFullName();
        this.role = user.getRole();
        this.active = user.isActive();
        this.createdDate = user.getCreatedDate();
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getFullName() { return fullName; }
    public Role getRole() { return role; }
    public boolean isActive() { return active; }
    public LocalDateTime getCreatedDate() { return createdDate; }
}