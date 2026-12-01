package com.fuelstation360.dealer.dto.request;

public final class DealerRequest {
    private DealerRequest() {}

    public record DealerInput(String username, String dealerCode, String dealerName, String email, String temporaryPassword,
            String confirmTemporaryPassword) {}

    public record ProfileInput(String businessName, String address, String city, String state, String pinCode,
            String contactNumber, String email, String primaryOmcName) {}
}
