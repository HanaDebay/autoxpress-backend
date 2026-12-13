package com.autoxpress.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

// A user changes his own password
public class ChangePasswordRequest {

    @NotBlank(message = "Your current password is required")
    private String currentPassword;

    @NotBlank(message = "The new password is required")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,64}$",
            message = "Password must be 8 to 64 characters with at least one letter and one digit")
    private String newPassword;

    @NotBlank(message = "Please type the new password again")
    private String confirmPassword;

    public ChangePasswordRequest() { }

    public String getCurrentPassword() { return currentPassword; }
    public void setCurrentPassword(String currentPassword) { this.currentPassword = currentPassword; }
    public String getNewPassword() { return newPassword; }
    public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
}