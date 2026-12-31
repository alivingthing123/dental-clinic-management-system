package com.dentalclinic.dto;

import jakarta.validation.constraints.*;
import jakarta.validation.Valid;

public class AccountDTO {
    public record Login(@NotBlank String username, @NotBlank String password) {
        @Override public String toString() { return "Login[credentials redacted]"; }
    }
    public record Register(
        @NotBlank @Pattern(regexp="[a-zA-Z0-9._-]{3,50}", message="Username must be 3–50 letters, digits, dots, underscores or hyphens") String username,
        @NotBlank @Size(min=8, max=72) String password,
        @NotBlank @Size(max=100) String name,
        @Email @Size(max=100) String email,
        @Size(max=20) String phoneNumber) {
        @Override public String toString() { return "Register[account details redacted]"; }
    }
    public record CreateStaff(@NotBlank String role, @NotNull @Valid Register account) {}
    public record UpdateStaff(@NotBlank String role, @NotNull Boolean isActive,
        @NotBlank @Size(max=100) String name, @Email @Size(max=100) String email,
        @Size(max=20) String phoneNumber,
        @Pattern(regexp="[a-zA-Z0-9._-]{3,50}", message="Username must be 3-50 letters, digits, dots, underscores or hyphens") String username,
        @Size(min=8, max=72)
        @Pattern(regexp="(?s).*\\S.*", message="New password must not be blank") String newPassword) {
        @Override public String toString() { return "UpdateStaff[account details redacted]"; }
    }
    public record Profile(@NotBlank @Size(max=100) String name, @Email @Size(max=100) String email,
        @Size(max=20) String phoneNumber) {}
    public record Password(@NotBlank String currentPassword, @NotBlank @Size(min=8, max=72) String newPassword) {
        @Override public String toString() { return "Password[credentials redacted]"; }
    }
}
