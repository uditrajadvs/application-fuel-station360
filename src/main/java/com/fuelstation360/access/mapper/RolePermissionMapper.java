package com.fuelstation360.access.mapper;

import java.util.List;

import com.fuelstation360.access.dto.response.RolePermissionResponse.Grant;
import com.fuelstation360.access.dto.response.RolePermissionResponse.Permission;
import com.fuelstation360.access.dto.response.RolePermissionResponse.StaffRole;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface RolePermissionMapper {

    Long ownedBusiness(@Param("businessId") long businessId, @Param("userId") long userId);

    Long lockOwnedBusiness(@Param("businessId") long businessId, @Param("userId") long userId);

    List<StaffRole> roles();

    Long lockRole(String roleCode);

    List<Permission> permissions();

    List<Grant> grants(long businessId);

    void revokeRemoved(@Param("businessId") long businessId, @Param("roleId") long roleId, @Param("codes") List<String> codes);

    void grantSelected(@Param("businessId") long businessId, @Param("roleId") long roleId,
            @Param("userId") long userId, @Param("codes") List<String> codes);

}
