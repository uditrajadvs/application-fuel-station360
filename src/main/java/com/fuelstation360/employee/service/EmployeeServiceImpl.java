package com.fuelstation360.employee.service;

import java.util.List;
import java.util.Locale;

import com.fuelstation360.auth.PasswordPolicy;
import com.fuelstation360.employee.dto.request.EmployeeRequest.EmployeeInput;
import com.fuelstation360.employee.dto.request.EmployeeRequest.UpdateEmployee;
import com.fuelstation360.employee.dto.response.EmployeeResponse.CreatedEmployee;
import com.fuelstation360.employee.dto.response.EmployeeResponse.Employee;
import com.fuelstation360.employee.dto.response.EmployeeResponse.EmployeeDetails;
import com.fuelstation360.employee.dto.response.EmployeeResponse.EmployeeRole;
import com.fuelstation360.employee.mapper.EmployeeMapper;

import org.springframework.context.annotation.Profile;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Profile("postgres")
@Service
public class EmployeeServiceImpl implements EmployeeService {
    private final EmployeeMapper employees;
    private final PasswordEncoder passwords;

    public EmployeeServiceImpl(EmployeeMapper employees, PasswordEncoder passwords) {
        this.employees = employees;
        this.passwords = passwords;
    }

    @Override
    public List<Employee> roster(long businessId, long actorId) {
        var roster = employees.roster(businessId, actorId);
        return roster;
    }

    @Override
    public List<EmployeeRole> roles(long businessId, long actorId) {
        requireOwner(businessId, actorId);
        return employees.roles();
    }

    @Override
    @Transactional
    public CreatedEmployee create(long businessId, EmployeeInput input, long actorId) {
        requireOwner(businessId, actorId);
        String name = required(input.displayName(), "Full name", 150);
        String phone = contactNumber(input.contactNumber());
        String username = required(input.username(), "Username", 100).toLowerCase(Locale.ROOT);
        if (!username.matches("[a-z0-9][a-z0-9._-]{2,99}")) {
            throw invalid("Enter a username of at least three letters, digits, dots, underscores or hyphens.");
        }
        String password = input.temporaryPassword();
        if (!PasswordPolicy.acceptsNewPassword(password)) {
            throw invalid("Temporary password must have at least 8 characters and at most 72 UTF-8 bytes.");
        }
        if (!password.equals(input.confirmTemporaryPassword())) {
            throw invalid("The temporary passwords do not match.");
        }
        String roleCode = required(input.roleCode(), "Role", 50);
        String status = Boolean.FALSE.equals(input.active()) ? "INACTIVE" : "ACTIVE";
        try {
            Long id = employees.create(businessId, actorId, username, passwords.encode(password),
                    name, phone, roleCode, status);
            if (id == null) {
                requireOwner(businessId, actorId);
                throw invalid("Choose an available employee role.");
            }
            return new CreatedEmployee(id);
        } catch (DuplicateKeyException duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already in use.");
        }
    }

    @Override
    public EmployeeDetails details(long businessId, long employeeId, long actorId) {
        var employee = employees.details(businessId, actorId, employeeId);
        if (employee == null) {
            throw employeeNotAvailable();
        }
        return employee;
    }

    @Override
    @Transactional
    public void update(long businessId, long employeeId, UpdateEmployee input, long actorId) {
        Long previousRoleId = employees.lockEmployeeRole(businessId, actorId, employeeId);
        if (previousRoleId == null) {
            throw employeeNotAvailable();
        }
        String name = required(input.displayName(), "Full name", 150);
        String phone = contactNumber(input.contactNumber());
        String roleCode = required(input.roleCode(), "Role", 50);
        Long roleId = employees.lockAssignableRole(roleCode);
        if (roleId == null) {
            throw invalid("Choose an available employee role.");
        }
        if (input.active() == null) {
            throw invalid("Choose whether the employee account is active.");
        }
        employees.updateEmployee(employeeId, name, phone, input.active() ? "ACTIVE" : "INACTIVE");
        employees.updateRole(employeeId, previousRoleId, roleId, actorId);
    }

    private static ResponseStatusException employeeNotAvailable() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not available.");
    }

    private static String contactNumber(String value) {
        String phone = required(value, "Contact number", 20);
        if (!phone.matches("\\+?[0-9][0-9 ()-]{6,19}")) {
            throw invalid("Enter a valid contact number.");
        }
        return phone;
    }

    private void requireOwner(long businessId, long userId) {
        if (!employees.ownsBusiness(businessId, userId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee roster not available.");
        }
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
}
