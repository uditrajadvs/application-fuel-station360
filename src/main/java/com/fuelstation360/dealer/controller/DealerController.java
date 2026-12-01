package com.fuelstation360.dealer.controller;

import com.fuelstation360.auth.SessionUser;
import com.fuelstation360.dealer.dto.request.DealerRequest.DealerInput;
import com.fuelstation360.dealer.dto.request.DealerRequest.ProfileInput;
import com.fuelstation360.dealer.dto.response.DealerResponse.CreatedDealer;
import com.fuelstation360.dealer.dto.response.DealerResponse.DealerProfile;
import com.fuelstation360.dealer.service.DealerService;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Profile("postgres")
@RestController
class DealerController {
    private final DealerService service;

    DealerController(DealerService service) {
        this.service = service;
    }

    @PostMapping("/api/v1/admin/dealers")
    @ResponseStatus(HttpStatus.CREATED)
    CreatedDealer create(@RequestBody DealerInput input,
            @AuthenticationPrincipal SessionUser actor) {
        return service.create(input, actor.id());
    }

    @GetMapping("/api/v1/dealer/profile")
    DealerProfile profile(@AuthenticationPrincipal SessionUser actor) {
        return service.profile(actor.id());
    }

    @PutMapping("/api/v1/dealer/profile")
    DealerProfile configure(@RequestBody ProfileInput input,
            @AuthenticationPrincipal SessionUser actor) {
        return service.configure(input, actor.id());
    }
}
