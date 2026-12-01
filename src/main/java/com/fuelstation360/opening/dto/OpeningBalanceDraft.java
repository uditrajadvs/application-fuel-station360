package com.fuelstation360.opening.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public record OpeningBalanceDraft(LocalDate effectiveDate, Cash cash, List<Stock> stock, Supplier supplier,
        List<Obligation> obligations, Set<Integer> completedSteps) {
    public record Cash(BigDecimal inHand, boolean cashOnlyConfirmed, List<BankAmount> banks) {}
    public record BankAmount(long id, BigDecimal amount) {}
    public record Stock(long id, BigDecimal litres, String remarks) {}
    public record Supplier(BigDecimal amount, String reference, String remarks) {}
    public record Obligation(String type, BigDecimal amount, String remarks) {}
}
