package com.fuelstation360.employee.controller;

import java.util.List;

import com.fuelstation360.auth.SessionUser;
import com.fuelstation360.employee.dto.request.EmployeeRequest.EmployeeInput;
import com.fuelstation360.employee.dto.request.EmployeeRequest.UpdateEmployee;
import com.fuelstation360.employee.dto.response.EmployeeResponse.CreatedEmployee;
import com.fuelstation360.employee.dto.response.EmployeeResponse.Employee;
import com.fuelstation360.employee.dto.response.EmployeeResponse.EmployeeDetails;
import com.fuelstation360.employee.dto.response.EmployeeResponse.EmployeeRole;
import com.fuelstation360.employee.service.EmployeeService;

import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Profile("postgres")
@RestController
class EmployeeController {
    private final EmployeeService service;

    EmployeeController(EmployeeService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/businesses/{businessId}/employees")
    ResponseEntity<List<Employee>> roster(@PathVariable long businessId,
            @AuthenticationPrincipal SessionUser user) {
        var roster = service.roster(businessId, user.id());
        return roster.isEmpty() ? ResponseEntity.notFound().build()
                : ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(roster);
    }

    @GetMapping("/api/v1/businesses/{businessId}/employees/roles")
    List<EmployeeRole> roles(@PathVariable long businessId,
            @AuthenticationPrincipal SessionUser user) {
        return service.roles(businessId, user.id());
    }

    @PostMapping("/api/v1/businesses/{businessId}/employees")
    @ResponseStatus(HttpStatus.CREATED)
    CreatedEmployee create(@PathVariable long businessId, @RequestBody EmployeeInput input,
            @AuthenticationPrincipal SessionUser owner) {
        return service.create(businessId, input, owner.id());
    }

    @GetMapping("/api/v1/businesses/{businessId}/employees/{employeeId}")
    ResponseEntity<EmployeeDetails> details(@PathVariable long businessId,
            @PathVariable long employeeId, @AuthenticationPrincipal SessionUser owner) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.details(businessId, employeeId, owner.id()));
    }

    @PutMapping("/api/v1/businesses/{businessId}/employees/{employeeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void update(@PathVariable long businessId, @PathVariable long employeeId,
            @RequestBody UpdateEmployee input, @AuthenticationPrincipal SessionUser owner) {
        service.update(businessId, employeeId, input, owner.id());
    }
}
