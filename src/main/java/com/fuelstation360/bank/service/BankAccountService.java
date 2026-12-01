package com.fuelstation360.bank.service;

import java.util.List;

import com.fuelstation360.bank.dto.request.BankAccountRequest;
import com.fuelstation360.bank.dto.response.BankAccountResponse;

public interface BankAccountService {
    List<BankAccountResponse> list(long businessId, long actorId);
    BankAccountResponse details(long businessId, long id, long actorId);
    void create(long businessId, long actorId, BankAccountRequest request);
    void update(long businessId, long id, long actorId, BankAccountRequest request);
    void changeStatus(long businessId, long id, long actorId, boolean active);
}
