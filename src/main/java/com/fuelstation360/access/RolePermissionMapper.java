package com.fuelstation360.access;

import java.util.List;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
interface RolePermissionMapper {
    String OWNER_SCOPE = """
            FROM businesses business
            JOIN users owner ON owner.business_id = business.id
            JOIN user_roles membership ON membership.user_id = owner.id
            JOIN roles owner_role ON owner_role.id = membership.role_id
            WHERE business.id = #{businessId} AND owner.id = #{userId}
              AND owner.user_type = 'BUSINESS_USER' AND owner.status = 'ACTIVE'
              AND owner_role.role_code = 'OWNER' AND owner_role.is_active
            """;

    String EDITABLE_ROLES = """
            is_active AND role_code IN ('MANAGER', 'CASHIER', 'ATTENDANT', 'OTHER')
            """;

    @Select("SELECT business.id " + OWNER_SCOPE)
    Long ownedBusiness(@Param("businessId") long businessId, @Param("userId") long userId);

    @Select("SELECT business.id " + OWNER_SCOPE + " FOR UPDATE OF business FOR SHARE OF owner, membership, owner_role")
    Long lockOwnedBusiness(@Param("businessId") long businessId, @Param("userId") long userId);

    @Select("""
            SELECT role_code AS code, role_name AS name FROM roles
            WHERE
            """ + EDITABLE_ROLES + """
            ORDER BY CASE role_code WHEN 'MANAGER' THEN 1 WHEN 'CASHIER' THEN 2 WHEN 'ATTENDANT' THEN 3 ELSE 4 END
            """)
    List<StaffRole> roles();

    @Select("SELECT id FROM roles WHERE role_code = #{roleCode} AND " + EDITABLE_ROLES + " FOR SHARE")
    Long lockRole(String roleCode);

    @Select("""
            SELECT permission_code AS code, module_name AS module, display_name AS name
            FROM permissions WHERE display_name IS NOT NULL ORDER BY id
            """)
    List<Permission> permissions();

    @Select("""
            SELECT role.role_code AS "roleCode", permission.permission_code AS "permissionCode"
            FROM business_role_permissions grant_record
            JOIN roles role ON role.id = grant_record.role_id
            JOIN permissions permission ON permission.id = grant_record.permission_id
            WHERE grant_record.business_id = #{businessId} AND role.is_active AND permission.display_name IS NOT NULL
            ORDER BY role.role_code, permission.id
            """)
    List<Grant> grants(long businessId);

    @Delete("""
            <script>
            DELETE FROM business_role_permissions grant_record
            USING permissions permission
            WHERE grant_record.business_id = #{businessId} AND grant_record.role_id = #{roleId}
              AND permission.id = grant_record.permission_id AND permission.display_name IS NOT NULL
            <if test="!codes.isEmpty()">
              AND permission.permission_code NOT IN
              <foreach collection="codes" item="code" open="(" separator="," close=")">#{code}</foreach>
            </if>
            </script>
            """)
    void revokeRemoved(@Param("businessId") long businessId, @Param("roleId") long roleId, @Param("codes") List<String> codes);

    @Insert("""
            <script>
            INSERT INTO business_role_permissions (business_id, role_id, permission_id, granted_by)
            SELECT #{businessId}, #{roleId}, permission.id, #{userId}
            FROM permissions permission WHERE permission.display_name IS NOT NULL AND permission.permission_code IN
            <foreach collection="codes" item="code" open="(" separator="," close=")">#{code}</foreach>
            ON CONFLICT (business_id, role_id, permission_id) DO NOTHING
            </script>
            """)
    void grantSelected(@Param("businessId") long businessId, @Param("roleId") long roleId,
            @Param("userId") long userId, @Param("codes") List<String> codes);

    record StaffRole(String code, String name) {}
    record Permission(String code, String module, String name) {}
    record Grant(String roleCode, String permissionCode) {}
}
