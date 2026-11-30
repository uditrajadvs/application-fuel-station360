package com.fuelstation360.auth;

import java.util.List;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
class AccessController {
    private final ObjectProvider<AccessMapper> mappers;

    AccessController(ObjectProvider<AccessMapper> mappers) {
        this.mappers = mappers;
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
    List<AccessMapper.Business> businesses(@AuthenticationPrincipal SessionUser user) {
        return mappers.getObject().findAccessibleBusinesses(user.id());
    }

    @GetMapping("/api/v1/businesses/{id}")
    AccessMapper.Business business(@PathVariable long id,
            @AuthenticationPrincipal SessionUser user) {
        AccessMapper.Business business = mappers.getObject().findAccessibleBusiness(user.id(), id);
        if (business == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Business not available");
        }
        return business;
    }

    record CsrfResponse(String headerName, String token) {}

    record Identity(String username, String userType, String displayName) {}
}
