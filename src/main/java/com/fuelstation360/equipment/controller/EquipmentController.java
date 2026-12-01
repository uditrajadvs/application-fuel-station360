package com.fuelstation360.equipment.controller;

import com.fuelstation360.auth.SessionUser;
import com.fuelstation360.equipment.dto.request.EquipmentRequest.DispenserInput;
import com.fuelstation360.equipment.dto.request.EquipmentRequest.NozzleInput;
import com.fuelstation360.equipment.dto.request.EquipmentRequest.TankInput;
import com.fuelstation360.equipment.dto.response.EquipmentResponse.Configuration;
import com.fuelstation360.equipment.service.EquipmentService;

import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Profile("postgres")
@RestController
@RequestMapping("/api/v1/businesses/{businessId}/equipment")
class EquipmentController {
    private final EquipmentService service;

    EquipmentController(EquipmentService service) {
        this.service = service;
    }

    @GetMapping
    ResponseEntity<Configuration> configuration(@PathVariable long businessId,
            @AuthenticationPrincipal SessionUser owner) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.configuration(businessId, owner.id()));
    }

    @PostMapping("/tanks")
    @ResponseStatus(HttpStatus.CREATED)
    void addTank(@PathVariable long businessId, @AuthenticationPrincipal SessionUser owner,
            @RequestBody TankInput input) {
        service.addTank(businessId, owner.id(), input);
    }

    @PutMapping("/tanks/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void editTank(@PathVariable long businessId, @PathVariable long id,
            @AuthenticationPrincipal SessionUser owner, @RequestBody TankInput input) {
        service.editTank(businessId, id, owner.id(), input);
    }

    @PostMapping("/dispensers")
    @ResponseStatus(HttpStatus.CREATED)
    void addDispenser(@PathVariable long businessId, @AuthenticationPrincipal SessionUser owner,
            @RequestBody DispenserInput input) {
        service.addDispenser(businessId, owner.id(), input);
    }

    @PutMapping("/dispensers/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void editDispenser(@PathVariable long businessId, @PathVariable long id,
            @AuthenticationPrincipal SessionUser owner, @RequestBody DispenserInput input) {
        service.editDispenser(businessId, id, owner.id(), input);
    }

    @PostMapping("/nozzles")
    @ResponseStatus(HttpStatus.CREATED)
    void addNozzle(@PathVariable long businessId, @AuthenticationPrincipal SessionUser owner,
            @RequestBody NozzleInput input) {
        service.addNozzle(businessId, owner.id(), input);
    }

    @PutMapping("/nozzles/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void editNozzle(@PathVariable long businessId, @PathVariable long id,
            @AuthenticationPrincipal SessionUser owner, @RequestBody NozzleInput input) {
        service.editNozzle(businessId, id, owner.id(), input);
    }
}
