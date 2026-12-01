package com.fuelstation360.employee.dto.request;

public final class EmployeeRequest {
    private EmployeeRequest() {}

    public record EmployeeInput(String displayName, String contactNumber, String roleCode, Boolean active,
            String username, String temporaryPassword, String confirmTemporaryPassword) {}

    public record UpdateEmployee(String displayName, String contactNumber, String roleCode, Boolean active) {}
}
