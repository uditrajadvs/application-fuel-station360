package com.fuelstation360.dealer.dto.response;

public final class DealerResponse {
    private DealerResponse() {}

    public record CreatedDealer(String username, String dealerCode, String status) {}

    public record DealerProfile(long id, String businessName, String dealerCode, String dealerName, String address,
            String city, String state, String pinCode, String contactNumber, String email,
            String primaryOmcName, String status) {}
}
