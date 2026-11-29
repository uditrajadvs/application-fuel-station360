package com.fuelstation360.auth;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
interface PasswordResetMapper {
    @Select("""
            SELECT id, email FROM users
            WHERE username = #{username} AND lower(email) = lower(#{email}) AND status = 'ACTIVE'
            """)
    Recipient recipient(@Param("username") String username, @Param("email") String email);

    @Insert("""
            INSERT INTO password_reset_tokens (user_id, token_hash, expires_at)
            VALUES (#{userId}, #{hash}, CURRENT_TIMESTAMP + INTERVAL '30 minutes')
            ON CONFLICT (user_id) DO UPDATE
            SET token_hash = EXCLUDED.token_hash, expires_at = EXCLUDED.expires_at
            WHERE password_reset_tokens.expires_at <= CURRENT_TIMESTAMP + INTERVAL '29 minutes'
            """)
    int issue(@Param("userId") long userId, @Param("hash") String hash);

    @Select(value = """
            DELETE FROM password_reset_tokens
            WHERE token_hash = #{hash} AND expires_at > CURRENT_TIMESTAMP
            RETURNING user_id
            """, affectData = true)
    Long consume(String hash);

    @Delete("DELETE FROM password_reset_tokens WHERE user_id = #{userId}")
    int invalidate(long userId);

    @Update("""
            UPDATE users SET password_hash = #{hash}, updated_at = CURRENT_TIMESTAMP,
                credential_version = credential_version + 1
            WHERE id = #{userId} AND status = 'ACTIVE'
            """)
    int replacePassword(@Param("userId") long userId, @Param("hash") String hash);

    record Recipient(long id, String email) {}
}
