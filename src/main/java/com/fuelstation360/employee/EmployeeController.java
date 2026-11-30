package com.fuelstation360.employee;

import java.util.List;
import java.util.Locale;

import com.fuelstation360.auth.PasswordPolicy;
import com.fuelstation360.auth.SessionUser;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Profile("postgres")
@RestController
class EmployeeController {
    private final EmployeeMapper employees;
    private final PasswordEncoder passwords;

    EmployeeController(EmployeeMapper employees, PasswordEncoder passwords) {
        this.employees = employees;
        this.passwords = passwords;
    }

    @GetMapping("/api/v1/businesses/{businessId}/employees")
    ResponseEntity<List<EmployeeMapper.Employee>> roster(@PathVariable long businessId,
            @AuthenticationPrincipal SessionUser user) {
        var roster = employees.roster(businessId, user.id());
        // An authorized owner is always included in their own business roster.
        if (roster.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(roster);
    }

    @GetMapping("/api/v1/businesses/{businessId}/employees/roles")
    List<EmployeeMapper.EmployeeRole> roles(@PathVariable long businessId,
            @AuthenticationPrincipal SessionUser user) {
        requireOwner(businessId, user.id());
        return employees.roles();
    }

    @PostMapping("/api/v1/businesses/{businessId}/employees")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public CreatedEmployee create(@PathVariable long businessId, @RequestBody EmployeeInput input,
            @AuthenticationPrincipal SessionUser owner) {
        requireOwner(businessId, owner.id());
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
            Long id = employees.create(businessId, owner.id(), username, passwords.encode(password),
                    name, phone, roleCode, status);
            if (id == null) {
                requireOwner(businessId, owner.id());
                throw invalid("Choose an available employee role.");
            }
            return new CreatedEmployee(id);
        } catch (DuplicateKeyException duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already in use.");
        }
    }

    @GetMapping("/api/v1/businesses/{businessId}/employees/{employeeId}")
    ResponseEntity<EmployeeMapper.EmployeeDetails> details(@PathVariable long businessId,
            @PathVariable long employeeId, @AuthenticationPrincipal SessionUser owner) {
        var employee = employees.details(businessId, owner.id(), employeeId);
        if (employee == null) {
            throw employeeNotAvailable();
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(employee);
    }

    @PutMapping("/api/v1/businesses/{businessId}/employees/{employeeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void update(@PathVariable long businessId, @PathVariable long employeeId,
            @RequestBody UpdateEmployee input, @AuthenticationPrincipal SessionUser owner) {
        Long previousRoleId = employees.lockEmployeeRole(businessId, owner.id(), employeeId);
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
        employees.updateRole(employeeId, previousRoleId, roleId, owner.id());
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

    record EmployeeInput(String displayName, String contactNumber, String roleCode, Boolean active,
            String username, String temporaryPassword, String confirmTemporaryPassword) {}

    record CreatedEmployee(long id) {}

    record UpdateEmployee(String displayName, String contactNumber, String roleCode, Boolean active) {}
}
