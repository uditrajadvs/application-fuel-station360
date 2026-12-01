package com.fuelstation360.access.dto.response;

import java.util.List;

public final class RolePermissionResponse {
    private RolePermissionResponse() {}

    public record Configuration(List<StaffRole> roles, List<Permission> permissions,
            List<Grant> grants) {}

    public record StaffRole(String code, String name) {}

    public record Permission(String code, String module, String name) {}

    public record Grant(String roleCode, String permissionCode) {}
}
