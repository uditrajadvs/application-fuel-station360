package com.fuelstation360.opening.service;

import com.fuelstation360.opening.dto.request.OpeningBalanceRequest.ReturnRequest;
import com.fuelstation360.opening.dto.request.OpeningBalanceRequest.SaveDraft;
import com.fuelstation360.opening.dto.request.OpeningBalanceRequest.Transition;
import com.fuelstation360.opening.dto.response.OpeningBalanceResponse;

public interface OpeningBalanceService {
    OpeningBalanceResponse read(long businessId, long actorId);
    OpeningBalanceResponse save(long businessId, long actorId, SaveDraft request);
    OpeningBalanceResponse submit(long businessId, long actorId, Transition request);
    OpeningBalanceResponse approve(long businessId, long actorId, Transition request);
    OpeningBalanceResponse returnToDraft(long businessId, long actorId, ReturnRequest request);
}
