package com.fuelstation360.auth.dto.response;

public final class AccessResponse {
    private AccessResponse() {}

    public record CsrfResponse(String headerName, String token) {}
    public record Identity(String username, String userType, String displayName) {}
    public record Business(long id, String code, String name) {}
}
