package com.fuelstation360.bank.dto.request;

public record BankAccountRequest(String bankName, String accountHolderName, String accountNumber,
        String confirmAccountNumber, String ifsc, String branchName, String accountType) {
    @Override
    public String toString() {
        return "BankAccountRequest[redacted]";
    }
}
