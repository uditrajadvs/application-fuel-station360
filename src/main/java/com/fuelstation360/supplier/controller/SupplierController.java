package com.fuelstation360.supplier.controller;

import java.util.List;

import com.fuelstation360.auth.SessionUser;
import com.fuelstation360.supplier.dto.request.SupplierRequest;
import com.fuelstation360.supplier.dto.response.SupplierResponse;
import com.fuelstation360.supplier.service.SupplierService;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("postgres")
@RequestMapping("/api/v1/businesses/{businessId}")
class SupplierController {
    private final SupplierService service;

    SupplierController(SupplierService service) {
        this.service = service;
    }

    @GetMapping("/primary-supplier")
    SupplierResponse get(@PathVariable long businessId, @AuthenticationPrincipal SessionUser actor) {
        return service.get(businessId, actor.id());
    }

    @PutMapping("/primary-supplier")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void update(@PathVariable long businessId, @AuthenticationPrincipal SessionUser actor,
            @RequestBody SupplierRequest request) {
        service.update(businessId, actor.id(), request);
    }

    @GetMapping("/suppliers")
    List<SupplierResponse> others(@PathVariable long businessId, @AuthenticationPrincipal SessionUser actor) {
        return service.others(businessId, actor.id());
    }

    @PostMapping("/suppliers")
    @ResponseStatus(HttpStatus.CREATED)
    void create(@PathVariable long businessId, @AuthenticationPrincipal SessionUser actor,
            @RequestBody SupplierRequest request) {
        service.saveOther(businessId, actor.id(), null, request);
    }

    @PutMapping("/suppliers/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void updateOther(@PathVariable long businessId, @PathVariable long id,
            @AuthenticationPrincipal SessionUser actor, @RequestBody SupplierRequest request) {
        service.saveOther(businessId, actor.id(), id, request);
    }
}
