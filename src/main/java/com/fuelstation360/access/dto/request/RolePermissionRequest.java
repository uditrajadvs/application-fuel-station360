package com.fuelstation360.access.dto.request;

import java.util.List;

public final class RolePermissionRequest {
    private RolePermissionRequest() {}

    public record Selection(List<String> permissionCodes) {}
}
