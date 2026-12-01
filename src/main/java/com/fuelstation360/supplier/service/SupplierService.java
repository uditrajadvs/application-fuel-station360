package com.fuelstation360.supplier.service;

import java.util.List;

import com.fuelstation360.supplier.dto.request.SupplierRequest;
import com.fuelstation360.supplier.dto.response.SupplierResponse;

public interface SupplierService {
    SupplierResponse get(long businessId, long actorId);

    void update(long businessId, long actorId, SupplierRequest request);

    List<SupplierResponse> others(long businessId, long actorId);

    void saveOther(long businessId, long actorId, Long id, SupplierRequest request);
}
