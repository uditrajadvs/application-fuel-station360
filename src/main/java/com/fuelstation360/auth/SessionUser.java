package com.fuelstation360.auth;

import java.util.List;

import com.fuelstation360.auth.mapper.AccessMapper;

import org.springframework.security.core.userdetails.User;

public final class SessionUser extends User {
    private final long id;
    private final String userType;
    private final String displayName;
    private final long credentialVersion;

    SessionUser(AccessMapper.Account account) {
        super(account.username(), account.passwordHash(), "ACTIVE".equals(account.status()),
                true, true, true, List.of());
        this.id = account.id();
        this.userType = account.userType();
        this.displayName = account.displayName();
        this.credentialVersion = account.credentialVersion();
    }

    public long id() {
        return id;
    }

    public String userType() {
        return userType;
    }

    public String displayName() {
        return displayName == null ? getUsername() : displayName;
    }

    long credentialVersion() {
        return credentialVersion;
    }
}
