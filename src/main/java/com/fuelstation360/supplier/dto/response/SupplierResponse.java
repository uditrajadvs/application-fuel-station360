package com.fuelstation360.supplier.dto.response;

public record SupplierResponse(Long id, long businessId, String name, String phone, String email, String code,
        String contactPerson, String gstin, String address, String category, boolean active) {}
