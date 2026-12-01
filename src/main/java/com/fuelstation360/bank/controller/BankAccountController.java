package com.fuelstation360.bank.controller;

import java.util.List;

import com.fuelstation360.auth.SessionUser;
import com.fuelstation360.bank.dto.request.BankAccountRequest;
import com.fuelstation360.bank.dto.response.BankAccountResponse;
import com.fuelstation360.bank.service.BankAccountService;
import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Profile("postgres")
@RestController
@RequestMapping("/api/v1/businesses/{businessId}/bank-accounts")
class BankAccountController {
    private final BankAccountService service;

    BankAccountController(BankAccountService service) {
        this.service = service;
    }

    @GetMapping
    ResponseEntity<List<BankAccountResponse>> list(@PathVariable long businessId,
            @AuthenticationPrincipal SessionUser actor) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.list(businessId, actor.id()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    void create(@PathVariable long businessId, @AuthenticationPrincipal SessionUser actor,
            @RequestBody BankAccountRequest request) {
        service.create(businessId, actor.id(), request);
    }

    @GetMapping("/{id}")
    ResponseEntity<BankAccountResponse> details(@PathVariable long businessId, @PathVariable long id,
            @AuthenticationPrincipal SessionUser actor) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.details(businessId, id, actor.id()));
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void update(@PathVariable long businessId, @PathVariable long id,
            @AuthenticationPrincipal SessionUser actor, @RequestBody BankAccountRequest request) {
        service.update(businessId, id, actor.id(), request);
    }

    @PatchMapping("/{id}/deactivate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deactivate(@PathVariable long businessId, @PathVariable long id, @AuthenticationPrincipal SessionUser actor) {
        service.changeStatus(businessId, id, actor.id(), false);
    }

    @PatchMapping("/{id}/activate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void activate(@PathVariable long businessId, @PathVariable long id, @AuthenticationPrincipal SessionUser actor) {
        service.changeStatus(businessId, id, actor.id(), true);
    }
}
