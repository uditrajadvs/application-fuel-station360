package com.fuelstation360.employee.mapper;

import java.util.List;

import com.fuelstation360.employee.dto.response.EmployeeResponse.Employee;
import com.fuelstation360.employee.dto.response.EmployeeResponse.EmployeeDetails;
import com.fuelstation360.employee.dto.response.EmployeeResponse.EmployeeRole;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface EmployeeMapper {

    List<Employee> roster(@Param("businessId") long businessId, @Param("userId") long userId);

    boolean ownsBusiness(@Param("businessId") long businessId, @Param("userId") long userId);

    List<EmployeeRole> roles();

    Long create(@Param("businessId") long businessId, @Param("userId") long userId,
            @Param("username") String username, @Param("passwordHash") String passwordHash,
            @Param("displayName") String displayName, @Param("contactNumber") String contactNumber,
            @Param("roleCode") String roleCode, @Param("status") String status);

    EmployeeDetails details(@Param("businessId") long businessId, @Param("userId") long userId,
            @Param("employeeId") long employeeId);

    Long lockEmployeeRole(@Param("businessId") long businessId, @Param("userId") long userId,
            @Param("employeeId") long employeeId);

    Long lockAssignableRole(@Param("roleCode") String roleCode);

    void updateEmployee(@Param("employeeId") long employeeId, @Param("displayName") String displayName,
            @Param("contactNumber") String contactNumber, @Param("status") String status);

    void updateRole(@Param("employeeId") long employeeId, @Param("previousRoleId") long previousRoleId,
            @Param("roleId") long roleId, @Param("userId") long userId);

}
