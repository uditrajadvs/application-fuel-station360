package com.fuelstation360.auth.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

import com.fuelstation360.auth.PasswordPolicy;
import com.fuelstation360.auth.dto.request.PasswordRequest.Forgot;
import com.fuelstation360.auth.dto.request.PasswordRequest.PasswordChange;
import com.fuelstation360.auth.dto.request.PasswordRequest.Reset;
import com.fuelstation360.auth.mapper.AccessMapper;
import com.fuelstation360.auth.mapper.PasswordResetMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Profile("postgres")
@Service
public class PasswordServiceImpl implements PasswordService {
    private static final Logger LOG = LoggerFactory.getLogger(PasswordServiceImpl.class);
    private final SecureRandom random = new SecureRandom();
    private final AccessMapper accounts;
    private final PasswordResetMapper resets;
    private final PasswordEncoder passwords;
    private final ObjectProvider<JavaMailSender> mail;
    private final String frontendUrl;
    private final String sender;

    public PasswordServiceImpl(AccessMapper accounts, PasswordResetMapper resets, PasswordEncoder passwords,
            ObjectProvider<JavaMailSender> mail,
            @Value("${FUEL360_PUBLIC_URL:http://127.0.0.1:4200}") String frontendUrl,
            @Value("${FUEL360_RESET_FROM:}") String sender) {
        this.accounts = accounts;
        this.resets = resets;
        this.passwords = passwords;
        this.mail = mail;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
        this.sender = sender;
    }

    @Override
    @Transactional
    public void change(long userId, PasswordChange input) {
        String next = input.newPassword();
        if (!PasswordPolicy.acceptsNewPassword(next) || !next.equals(input.confirmNewPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Enter the same new password twice, with 8 or more characters and at most 72 UTF-8 bytes.");
        }
        String previousHash = accounts.findActivePasswordHash(userId);
        String current = input.currentPassword();
        if (previousHash == null || !PasswordPolicy.fitsEncoder(current)
                || !passwords.matches(current, previousHash)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The current password is incorrect.");
        }
        if (current.equals(next)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a different new password.");
        }
        resets.invalidate(userId);
        if (accounts.changePassword(userId, previousHash, passwords.encode(next)) != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The account changed. Sign in again and retry.");
        }
    }

    @Override
    public void forgot(Forgot input) {
        JavaMailSender mailer = mail.getIfAvailable();
        if (mailer == null || sender.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Password recovery email is not configured.");
        }
        if (input.username() == null || input.email() == null
                || input.username().length() > 100 || input.email().length() > 150) {
            return;
        }
        var recipient = resets.recipient(input.username().strip(), input.email().strip());
        if (recipient == null) {
            return;
        }
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        if (resets.issue(recipient.id(), hash(token)) == 0) {
            return;
        }
        var message = new SimpleMailMessage();
        message.setFrom(sender);
        message.setTo(recipient.email());
        message.setSubject("Reset your FuelStation360 password");
        message.setText("Use this link within 30 minutes to reset your FuelStation360 password:"
                + "\n\n" + frontendUrl + "/reset-password#token=" + token
                + "\n\nIf you did not request this, you can ignore this message.");
        try {
            mailer.send(message);
        } catch (MailException failure) {
            LOG.warn("Password recovery email delivery failed ({})", failure.getClass().getSimpleName());
        }
    }

    @Override
    @Transactional
    public void reset(Reset input) {
        String password = input.newPassword();
        if (!PasswordPolicy.acceptsNewPassword(password) || !password.equals(input.confirmNewPassword())) {
            throw invalid("Enter the same new password twice, with 8 or more characters and at most 72 UTF-8 bytes.");
        }
        if (input.token() == null || !input.token().matches("[A-Za-z0-9_-]{43}")) {
            throw invalid("The reset link is invalid or expired.");
        }
        Long userId = resets.consume(hash(input.token()));
        if (userId == null || resets.replacePassword(userId, passwords.encode(password)) != 1) {
            throw invalid("The reset link is invalid or expired.");
        }
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException failure) {
            throw new IllegalStateException("SHA-256 is unavailable", failure);
        }
    }

    private static ResponseStatusException invalid(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
