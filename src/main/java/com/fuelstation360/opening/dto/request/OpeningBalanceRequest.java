package com.fuelstation360.opening.dto.request;

import com.fuelstation360.opening.dto.OpeningBalanceDraft;

public final class OpeningBalanceRequest {
    private OpeningBalanceRequest() {}

    public record SaveDraft(int revision, OpeningBalanceDraft draft) {}
    public record Transition(int revision) {}
    public record ReturnRequest(int revision, String reason) {}
}
