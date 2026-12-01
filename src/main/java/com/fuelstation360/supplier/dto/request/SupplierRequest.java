package com.fuelstation360.supplier.dto.request;

public record SupplierRequest(String name, String phone, String email, String code, String contactPerson,
        String gstin, String address, String category, Boolean active) {}
