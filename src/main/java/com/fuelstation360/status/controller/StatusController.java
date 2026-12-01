package com.fuelstation360.status.controller;

import com.fuelstation360.status.dto.response.StatusResponse;
import com.fuelstation360.status.service.StatusService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class StatusController {
    private final StatusService service;

    StatusController(StatusService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/status")
    StatusResponse status() {
        return service.status();
    }
}
