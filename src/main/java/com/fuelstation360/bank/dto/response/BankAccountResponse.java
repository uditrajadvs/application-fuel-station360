package com.fuelstation360.bank.dto.response;

public record BankAccountResponse(long id, String bankName, String accountHolderName, String accountType,
        String lastFour, String ifsc, String branchName, String status, boolean numberConfigured) {}
