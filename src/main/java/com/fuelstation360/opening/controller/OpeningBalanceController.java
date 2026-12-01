package com.fuelstation360.opening.controller;

import java.util.List;

import com.fuelstation360.auth.SessionUser;
import com.fuelstation360.opening.dto.request.OpeningBalanceRequest.ReturnRequest;
import com.fuelstation360.opening.dto.request.OpeningBalanceRequest.SaveDraft;
import com.fuelstation360.opening.dto.request.OpeningBalanceRequest.Transition;
import com.fuelstation360.opening.dto.response.OpeningBalanceResponse;
import com.fuelstation360.opening.dto.response.OpeningBalanceResponse.Bank;
import com.fuelstation360.opening.service.OpeningBalanceService;
import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Profile("postgres")
@RestController
@RequestMapping("/api/v1/businesses/{businessId}/opening-balances")
class OpeningBalanceController {
    private final OpeningBalanceService service;

    OpeningBalanceController(OpeningBalanceService service) {
        this.service = service;
    }

    @GetMapping
    ResponseEntity<OpeningBalanceResponse> read(@PathVariable long businessId, @AuthenticationPrincipal SessionUser actor) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.read(businessId, actor.id()));
    }

    @GetMapping("/eligible-bank-accounts")
    ResponseEntity<List<Bank>> eligibleBankAccounts(@PathVariable long businessId,
            @AuthenticationPrincipal SessionUser actor) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.eligibleBankAccounts(businessId, actor.id()));
    }

    @PutMapping
    OpeningBalanceResponse save(@PathVariable long businessId, @AuthenticationPrincipal SessionUser actor,
            @RequestBody SaveDraft request) {
        return service.save(businessId, actor.id(), request);
    }

    @PutMapping("/submit")
    OpeningBalanceResponse submit(@PathVariable long businessId, @AuthenticationPrincipal SessionUser actor,
            @RequestBody Transition request) {
        return service.submit(businessId, actor.id(), request);
    }

    @PutMapping("/approve")
    OpeningBalanceResponse approve(@PathVariable long businessId, @AuthenticationPrincipal SessionUser actor,
            @RequestBody Transition request) {
        return service.approve(businessId, actor.id(), request);
    }

    @PutMapping("/return")
    OpeningBalanceResponse returnToDraft(@PathVariable long businessId, @AuthenticationPrincipal SessionUser actor,
            @RequestBody ReturnRequest request) {
        return service.returnToDraft(businessId, actor.id(), request);
    }
}
