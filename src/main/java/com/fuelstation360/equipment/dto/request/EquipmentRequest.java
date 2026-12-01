package com.fuelstation360.equipment.dto.request;

import java.math.BigDecimal;

public final class EquipmentRequest {
    private EquipmentRequest() {}

    public record TankInput(String code, long productId, BigDecimal capacityLitres, Boolean active) {}

    public record DispenserInput(String code) {}

    public record NozzleInput(String code, Long dispenserId, long productId, long tankId) {}
}
