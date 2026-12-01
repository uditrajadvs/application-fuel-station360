package com.fuelstation360.supplier.mapper;

import java.util.List;

import com.fuelstation360.supplier.dto.request.SupplierRequest;
import com.fuelstation360.supplier.dto.response.SupplierResponse;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SupplierMapper {
    SupplierResponse find(@Param("businessId") long businessId, @Param("actorId") long actorId);

    List<SupplierResponse> others(@Param("businessId") long businessId, @Param("actorId") long actorId);

    int createOther(@Param("businessId") long businessId, @Param("actorId") long actorId,
            @Param("supplier") SupplierRequest supplier);

    int updateOther(@Param("businessId") long businessId, @Param("actorId") long actorId,
            @Param("id") long id, @Param("supplier") SupplierRequest supplier);

    int update(@Param("businessId") long businessId, @Param("actorId") long actorId,
            @Param("supplier") SupplierRequest supplier);
}
