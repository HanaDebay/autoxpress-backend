package com.autoxpress.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

// An administrator sets a new password for a user who forgot theirs
public class ResetPasswordRequest {

    @NotBlank(message = "The new password is required")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,64}$",
            message = "Password must be 8 to 64 characters with at least one letter and one digit")
    private String newPassword;

    public ResetPasswordRequest() { }

    public String getNewPassword() { return newPassword; }
    public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
}