package com.fuelstation360.auth;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
interface AccessMapper {
    @Select("""
            SELECT id, username, password_hash AS "passwordHash", status,
                user_type AS "userType", display_name AS "displayName",
                credential_version AS "credentialVersion"
            FROM users WHERE username = #{username}
            """)
    Account findAccount(String username);

    @Select("SELECT password_hash FROM users WHERE id = #{id} AND status = 'ACTIVE'")
    String findActivePasswordHash(long id);

    @Select("SELECT credential_version FROM users WHERE id = #{id} AND status = 'ACTIVE'")
    Long activeCredentialVersion(long id);

    @Update("""
            UPDATE users SET password_hash = #{newHash}, updated_at = CURRENT_TIMESTAMP,
                credential_version = credential_version + 1
            WHERE id = #{id} AND status = 'ACTIVE' AND password_hash = #{previousHash}
            """)
    int changePassword(@Param("id") long id, @Param("previousHash") String previousHash,
            @Param("newHash") String newHash);

    String ACCESSIBLE_BUSINESSES = """
            SELECT b.id, b.business_code AS code, b.business_name AS name
            FROM businesses b
            JOIN users u ON u.id = #{userId} AND u.status = 'ACTIVE'
            WHERE (
                (u.user_type = 'BUSINESS_USER' AND u.business_id = b.id)
                OR (u.user_type = 'CENTRAL_ADMIN' AND EXISTS (
                    SELECT 1 FROM admin_business_access a
                    WHERE a.user_id = u.id AND a.business_id = b.id
                ))
              )
            """;

    @Select(ACCESSIBLE_BUSINESSES + " AND b.id = #{businessId}")
    Business findAccessibleBusiness(@Param("userId") long userId, @Param("businessId") long businessId);

    @Select(ACCESSIBLE_BUSINESSES + " ORDER BY b.business_name, b.id")
    List<Business> findAccessibleBusinesses(@Param("userId") long userId);

    record Account(long id, String username, String passwordHash, String status, String userType,
            String displayName, long credentialVersion) {}

    record Business(long id, String code, String name) {}
}
