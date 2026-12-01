package com.fuelstation360.employee.dto.response;

public final class EmployeeResponse {
    private EmployeeResponse() {}

    public record CreatedEmployee(long id) {}

    public record Employee(long id, String username, String displayName, String status, String roles,
            String contactNumber, boolean editable) {}

    public record EmployeeDetails(String username, String displayName, String contactNumber, String roleCode, boolean active) {}

    public record EmployeeRole(String code, String name, String description) {}
}
