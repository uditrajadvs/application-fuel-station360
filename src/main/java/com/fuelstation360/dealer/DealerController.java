package com.fuelstation360.dealer;

import java.util.Locale;

import com.fuelstation360.auth.PasswordPolicy;
import com.fuelstation360.auth.SessionUser;

import org.springframework.context.annotation.Profile;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Profile("postgres")
@RestController
class DealerController {
    private final DealerMapper dealers;
    private final PasswordEncoder passwords;

    DealerController(DealerMapper dealers, PasswordEncoder passwords) {
        this.dealers = dealers;
        this.passwords = passwords;
    }

    @PostMapping("/api/v1/admin/dealers")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public CreatedDealer create(@RequestBody DealerInput input,
            @AuthenticationPrincipal SessionUser actor) {
        if (dealers.lockApplicationAdmin(actor.id()) == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        String username = required(input.username(), "Username", 100).toLowerCase(Locale.ROOT);
        if (!username.matches("[a-z0-9][a-z0-9._-]{2,99}")) {
            throw invalid("Username must have at least three letters, digits, dots, underscores or hyphens.");
        }
        String dealerCode = required(input.dealerCode(), "Dealer code", 50).toUpperCase(Locale.ROOT);
        if (!dealerCode.matches("[A-Z0-9][A-Z0-9-]*")) {
            throw invalid("Dealer code must use letters, digits or hyphens.");
        }
        String dealerName = required(input.dealerName(), "Dealer name", 150);
        String email = required(input.email(), "Registered email", 150);
        if (!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            throw invalid("Enter a valid registered email address.");
        }
        String password = input.temporaryPassword();
        if (!PasswordPolicy.acceptsNewPassword(password)) {
            throw invalid("Temporary password must have at least 8 characters and at most 72 UTF-8 bytes.");
        }
        if (!password.equals(input.confirmTemporaryPassword())) {
            throw invalid("The temporary passwords do not match.");
        }
        try {
            long businessId = dealers.createBusiness(dealerCode, dealerName, actor.id());
            long userId = dealers.createOwner(businessId, username, passwords.encode(password), email);
            if (dealers.assignOwner(userId, actor.id()) != 1) {
                throw new IllegalStateException("The active OWNER role is required for dealer provisioning.");
            }
            return new CreatedDealer(username, dealerCode, "DRAFT");
        } catch (DuplicateKeyException duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username or dealer code already exists");
        }
    }

    @GetMapping("/api/v1/dealer/profile")
    DealerMapper.Profile profile(@AuthenticationPrincipal SessionUser actor) {
        DealerMapper.Profile profile = dealers.profile(actor.id());
        if (profile == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return profile;
    }

    @PutMapping("/api/v1/dealer/profile")
    @Transactional
    public DealerMapper.Profile configure(@RequestBody ProfileInput input,
            @AuthenticationPrincipal SessionUser actor) {
        String pin = required(input.pinCode(), "PIN code", 6);
        if (!pin.matches("[1-9][0-9]{5}")) {
            throw invalid("Enter a valid six-digit PIN code.");
        }
        String phone = required(input.contactNumber(), "Contact number", 20);
        if (!phone.matches("\\+?[0-9][0-9 ()-]{6,19}")) {
            throw invalid("Enter a valid contact number.");
        }
        String email = input.email() == null || input.email().isBlank() ? null
                : required(input.email(), "Email", 150);
        if (email != null && !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            throw invalid("Enter a valid email address.");
        }
        ProfileInput profile = new ProfileInput(required(input.businessName(), "Business name", 150),
                required(input.address(), "Address", 1000), required(input.city(), "City or district", 150),
                required(input.state(), "State", 150), pin, phone, email,
                required(input.primaryOmcName(), "Primary OMC", 150));
        if (dealers.updateProfile(actor.id(), profile) != 1) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return profile(actor);
    }

    private static String required(String value, String label, int maxLength) {
        if (value == null || value.isBlank() || value.strip().length() > maxLength) {
            throw invalid(label + " is required and must be at most " + maxLength + " characters.");
        }
        return value.strip();
    }

    private static ResponseStatusException invalid(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    record DealerInput(String username, String dealerCode, String dealerName, String email, String temporaryPassword,
            String confirmTemporaryPassword) {}

    record CreatedDealer(String username, String dealerCode, String status) {}

    record ProfileInput(String businessName, String address, String city, String state, String pinCode,
            String contactNumber, String email, String primaryOmcName) {}
}
