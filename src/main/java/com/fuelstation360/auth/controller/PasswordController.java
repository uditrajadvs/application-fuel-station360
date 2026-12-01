package com.fuelstation360.auth.controller;

import com.fuelstation360.auth.SessionUser;
import com.fuelstation360.auth.dto.request.PasswordRequest.Forgot;
import com.fuelstation360.auth.dto.request.PasswordRequest.PasswordChange;
import com.fuelstation360.auth.dto.request.PasswordRequest.Reset;
import com.fuelstation360.auth.service.PasswordService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Profile("postgres")
@RestController
class PasswordController {
    private final PasswordService service;

    PasswordController(PasswordService service) {
        this.service = service;
    }

    @PostMapping("/api/v1/auth/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void change(@RequestBody PasswordChange input, Authentication authentication,
            HttpServletRequest request, HttpServletResponse response) {
        var user = (SessionUser) authentication.getPrincipal();
        service.change(user.id(), input);
        new SecurityContextLogoutHandler().logout(request, response, authentication);
    }

    @PostMapping("/api/v1/auth/password/forgot")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void forgot(@RequestBody Forgot input) {
        service.forgot(input);
    }

    @PostMapping("/api/v1/auth/password/reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void reset(@RequestBody Reset input) {
        service.reset(input);
    }
}
