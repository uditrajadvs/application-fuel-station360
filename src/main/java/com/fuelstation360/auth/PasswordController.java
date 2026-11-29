package com.fuelstation360.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Profile("postgres")
@RestController
class PasswordController {
    private final AccessMapper accounts;
    private final PasswordResetMapper resets;
    private final PasswordEncoder passwords;

    PasswordController(AccessMapper accounts, PasswordResetMapper resets, PasswordEncoder passwords) {
        this.accounts = accounts;
        this.resets = resets;
        this.passwords = passwords;
    }

    @PostMapping("/api/v1/auth/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void change(@RequestBody PasswordChange input, Authentication authentication,
            HttpServletRequest request, HttpServletResponse response) {
        String next = input.newPassword();
        if (!PasswordPolicy.acceptsNewPassword(next) || !next.equals(input.confirmNewPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Enter the same new password twice, with 8 or more characters and at most 72 UTF-8 bytes.");
        }
        var user = (SessionUser) authentication.getPrincipal();
        String previousHash = accounts.findActivePasswordHash(user.id());
        String current = input.currentPassword();
        if (previousHash == null || !PasswordPolicy.fitsEncoder(current)
                || !passwords.matches(current, previousHash)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The current password is incorrect.");
        }
        if (current.equals(next)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a different new password.");
        }
        resets.invalidate(user.id());
        if (accounts.changePassword(user.id(), previousHash, passwords.encode(next)) != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The account changed. Sign in again and retry.");
        }
        new SecurityContextLogoutHandler().logout(request, response, authentication);
    }

    record PasswordChange(String currentPassword, String newPassword, String confirmNewPassword) {}
}
