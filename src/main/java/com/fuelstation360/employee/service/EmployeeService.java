package com.fuelstation360.employee.service;

import java.util.List;

import com.fuelstation360.employee.dto.request.EmployeeRequest.EmployeeInput;
import com.fuelstation360.employee.dto.request.EmployeeRequest.UpdateEmployee;
import com.fuelstation360.employee.dto.response.EmployeeResponse.CreatedEmployee;
import com.fuelstation360.employee.dto.response.EmployeeResponse.Employee;
import com.fuelstation360.employee.dto.response.EmployeeResponse.EmployeeDetails;
import com.fuelstation360.employee.dto.response.EmployeeResponse.EmployeeRole;

public interface EmployeeService {
    List<Employee> roster(long businessId, long actorId);
    List<EmployeeRole> roles(long businessId, long actorId);
    CreatedEmployee create(long businessId, EmployeeInput input, long actorId);
    EmployeeDetails details(long businessId, long employeeId, long actorId);
    void update(long businessId, long employeeId, UpdateEmployee input, long actorId);
}
