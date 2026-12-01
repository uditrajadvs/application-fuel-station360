package com.fuelstation360.equipment.dto.response;

import java.math.BigDecimal;
import java.util.List;

public final class EquipmentResponse {
    private EquipmentResponse() {}

    public record Configuration(List<Product> products, List<Tank> tanks,
            List<Dispenser> dispensers, List<Nozzle> nozzles) {}

    public record Product(long id, String name) {}

    public record Tank(long id, String code, long productId, BigDecimal capacityLitres, boolean active) {}

    public record Dispenser(long id, String code, long nozzleCount) {}

    public record Nozzle(long id, String code, Long dispenserId, long productId, long tankId) {}
}
