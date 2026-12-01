package com.fuelstation360.opening.dto.response;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import com.fuelstation360.opening.dto.OpeningBalanceDraft;

public record OpeningBalanceResponse(String status, int revision, String businessStatus, boolean canApprove,
        References references, OpeningBalanceDraft draft, OffsetDateTime submittedAt, OffsetDateTime approvedAt) {
    public record References(String businessName, String supplier, List<Bank> banks, List<Tank> tanks) {}
    public record Bank(long id, String name, String code, String lastFour, String accountHolderName, String ifsc) {}
    public record Tank(long id, String code, String fuelType, BigDecimal capacityLitres) {}
}
