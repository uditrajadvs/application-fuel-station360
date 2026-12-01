package com.fuelstation360.auth.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface PasswordResetMapper {
    Recipient recipient(@Param("username") String username, @Param("email") String email);

    int issue(@Param("userId") long userId, @Param("hash") String hash);

    Long consume(String hash);

    int invalidate(long userId);

    int replacePassword(@Param("userId") long userId, @Param("hash") String hash);

    record Recipient(long id, String email) {}
}
