package com.fuelstation360.auth;

import java.nio.charset.StandardCharsets;

public final class PasswordPolicy {
    private PasswordPolicy() {}

    public static boolean acceptsNewPassword(String password) {
        return password != null && !password.isBlank() && password.length() >= 8
                && fitsEncoder(password);
    }

    public static boolean fitsEncoder(String password) {
        return password != null && password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
