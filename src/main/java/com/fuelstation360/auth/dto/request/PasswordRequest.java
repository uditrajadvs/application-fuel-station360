package com.fuelstation360.auth.dto.request;

public final class PasswordRequest {
    private PasswordRequest() {}

    public record PasswordChange(String currentPassword, String newPassword, String confirmNewPassword) {}
    public record Forgot(String username, String email) {}
    public record Reset(String token, String newPassword, String confirmNewPassword) {}
}
