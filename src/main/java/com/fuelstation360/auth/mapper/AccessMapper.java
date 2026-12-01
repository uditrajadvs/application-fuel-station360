package com.fuelstation360.auth.mapper;

import java.util.List;

import com.fuelstation360.auth.dto.response.AccessResponse.Business;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AccessMapper {
    Account findAccount(String username);

    String findActivePasswordHash(long id);

    Long activeCredentialVersion(long id);

    int changePassword(@Param("id") long id, @Param("previousHash") String previousHash,
            @Param("newHash") String newHash);

    Business findAccessibleBusiness(@Param("userId") long userId, @Param("businessId") long businessId);

    List<Business> findAccessibleBusinesses(@Param("userId") long userId);

    record Account(long id, String username, String passwordHash, String status, String userType,
            String displayName, long credentialVersion) {}

}
