package com.fuelstation360.auth.controller;

import java.util.List;

import com.fuelstation360.auth.SessionUser;
import com.fuelstation360.auth.dto.response.AccessResponse.Business;
import com.fuelstation360.auth.dto.response.AccessResponse.CsrfResponse;
import com.fuelstation360.auth.dto.response.AccessResponse.Identity;
import com.fuelstation360.auth.service.BusinessAccessService;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AccessController {
    private final BusinessAccessService service;

    AccessController(BusinessAccessService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/auth/csrf")
    ResponseEntity<CsrfResponse> csrf(CsrfToken token) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new CsrfResponse(token.getHeaderName(), token.getToken()));
    }

    @GetMapping("/api/v1/auth/me")
    Identity me(@AuthenticationPrincipal SessionUser user) {
        return new Identity(user.getUsername(), user.userType(), user.displayName());
    }

    @GetMapping("/api/v1/businesses")
    List<Business> businesses(@AuthenticationPrincipal SessionUser user) {
        return service.businesses(user.id());
    }

    @GetMapping("/api/v1/businesses/{id}")
    Business business(@PathVariable long id,
            @AuthenticationPrincipal SessionUser user) {
        return service.business(user.id(), id);
    }
}
