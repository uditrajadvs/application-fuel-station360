package com.fuelstation360.employee;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
interface EmployeeMapper {
    String OWNER_ACCESS = """
            EXISTS (
                SELECT 1 FROM users requester
                JOIN user_roles membership ON membership.user_id = requester.id
                JOIN roles permission_role ON permission_role.id = membership.role_id
                WHERE requester.id = #{userId} AND requester.business_id = #{businessId}
                  AND requester.status = 'ACTIVE' AND requester.user_type = 'BUSINESS_USER'
                  AND permission_role.role_code = 'OWNER' AND permission_role.is_active
            )
            """;

    String STAFF_CODES = "('MANAGER', 'CASHIER', 'ATTENDANT', 'OTHER')";
    String EMPLOYEE_ROLES = "is_active AND role_code IN " + STAFF_CODES;
    String EDITABLE_EMPLOYEE = """
            FROM users employee
            JOIN user_roles assignment ON assignment.user_id = employee.id
            JOIN roles role ON role.id = assignment.role_id
            WHERE employee.id = #{employeeId} AND employee.business_id = #{businessId}
              AND employee.user_type = 'BUSINESS_USER'
              AND NOT EXISTS (
                SELECT 1 FROM user_roles other_assignment
                WHERE other_assignment.user_id = employee.id AND other_assignment.role_id <> assignment.role_id
              )
              AND
            """ + OWNER_ACCESS + " AND role.role_code IN " + STAFF_CODES;

    @Select("""
            SELECT employee.id, employee.username,
                COALESCE(employee.display_name, employee.username) AS "displayName",
                employee.status, string_agg(role.role_name, ', ' ORDER BY role.role_name)
                    FILTER (WHERE role.is_active) AS roles,
                employee.mobile_number AS "contactNumber",
                count(assignment.role_id) = 1 AND coalesce(bool_and(role.role_code IN
            """ + STAFF_CODES + """
                ), false) AS editable
            FROM users employee
            LEFT JOIN user_roles assignment ON assignment.user_id = employee.id
            LEFT JOIN roles role ON role.id = assignment.role_id
            WHERE employee.business_id = #{businessId} AND employee.user_type = 'BUSINESS_USER'
              AND
            """ + OWNER_ACCESS + """
            GROUP BY employee.id
            ORDER BY COALESCE(employee.display_name, employee.username), employee.id
            """)
    List<Employee> roster(@Param("businessId") long businessId, @Param("userId") long userId);

    @Select("SELECT " + OWNER_ACCESS)
    boolean ownsBusiness(@Param("businessId") long businessId, @Param("userId") long userId);

    @Select("""
            SELECT role_code AS code, role_name AS name, description FROM roles WHERE
            """ + EMPLOYEE_ROLES + " ORDER BY role_name")
    List<EmployeeRole> roles();

    @Select(value = """
            WITH selected_role AS (
                SELECT id FROM roles WHERE role_code = #{roleCode} AND
            """ + EMPLOYEE_ROLES + """
            ), new_employee AS (
                INSERT INTO users (business_id, username, password_hash, display_name, mobile_number, user_type, status)
                SELECT #{businessId}, #{username}, #{passwordHash}, #{displayName}, #{contactNumber},
                       'BUSINESS_USER', #{status}
                FROM selected_role WHERE
            """ + OWNER_ACCESS + """
                RETURNING id
            )
            INSERT INTO user_roles (user_id, role_id, assigned_by)
            SELECT new_employee.id, selected_role.id, #{userId} FROM new_employee CROSS JOIN selected_role
            RETURNING user_id
            """, affectData = true)
    Long create(@Param("businessId") long businessId, @Param("userId") long userId,
            @Param("username") String username, @Param("passwordHash") String passwordHash,
            @Param("displayName") String displayName, @Param("contactNumber") String contactNumber,
            @Param("roleCode") String roleCode, @Param("status") String status);

    @Select("""
            SELECT employee.username, COALESCE(employee.display_name, employee.username) AS "displayName",
                employee.mobile_number AS "contactNumber", role.role_code AS "roleCode",
                employee.status = 'ACTIVE' AS active
            """ + EDITABLE_EMPLOYEE)
    EmployeeDetails details(@Param("businessId") long businessId, @Param("userId") long userId,
            @Param("employeeId") long employeeId);

    @Select("SELECT assignment.role_id " + EDITABLE_EMPLOYEE + " FOR UPDATE OF employee, assignment")
    Long lockEmployeeRole(@Param("businessId") long businessId, @Param("userId") long userId,
            @Param("employeeId") long employeeId);

    @Select("SELECT id FROM roles WHERE role_code = #{roleCode} AND " + EMPLOYEE_ROLES + " FOR SHARE")
    Long lockAssignableRole(@Param("roleCode") String roleCode);

    @Update("""
            UPDATE users SET display_name = #{displayName}, mobile_number = #{contactNumber},
                credential_version = credential_version + CASE WHEN status <> #{status} THEN 1 ELSE 0 END,
                status = #{status}, updated_at = CURRENT_TIMESTAMP
            WHERE id = #{employeeId}
            """)
    void updateEmployee(@Param("employeeId") long employeeId, @Param("displayName") String displayName,
            @Param("contactNumber") String contactNumber, @Param("status") String status);

    @Update("""
            UPDATE user_roles SET role_id = #{roleId}, assigned_by = #{userId}, assigned_at = CURRENT_TIMESTAMP
            WHERE user_id = #{employeeId} AND role_id = #{previousRoleId} AND role_id <> #{roleId}
            """)
    void updateRole(@Param("employeeId") long employeeId, @Param("previousRoleId") long previousRoleId,
            @Param("roleId") long roleId, @Param("userId") long userId);

    record Employee(long id, String username, String displayName, String status, String roles,
            String contactNumber, boolean editable) {}

    record EmployeeDetails(String username, String displayName, String contactNumber, String roleCode, boolean active) {}

    record EmployeeRole(String code, String name, String description) {}
}
