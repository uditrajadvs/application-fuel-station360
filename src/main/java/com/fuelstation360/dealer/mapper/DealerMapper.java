package com.fuelstation360.dealer.mapper;

import com.fuelstation360.dealer.dto.request.DealerRequest.ProfileInput;
import com.fuelstation360.dealer.dto.response.DealerResponse.DealerProfile;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface DealerMapper {
    Long lockApplicationAdmin(long id);

    long createBusiness(@Param("dealerCode") String dealerCode, @Param("dealerName") String dealerName,
            @Param("adminId") long adminId);

    long createOwner(@Param("businessId") long businessId, @Param("username") String username,
            @Param("hash") String hash, @Param("email") String email);

    int assignOwner(@Param("userId") long userId, @Param("adminId") long adminId);

    DealerProfile profile(@Param("userId") long userId);

    int updateProfile(@Param("userId") long userId, @Param("profile") ProfileInput profile);

}
