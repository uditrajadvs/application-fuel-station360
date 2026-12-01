package com.fuelstation360.access.controller;

import com.fuelstation360.access.dto.request.RolePermissionRequest.Selection;
import com.fuelstation360.access.dto.response.RolePermissionResponse.Configuration;
import com.fuelstation360.access.service.RolePermissionService;
import com.fuelstation360.auth.SessionUser;

import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Profile("postgres")
@RestController
@RequestMapping("/api/v1/businesses/{businessId}/role-permissions")
class RolePermissionController {
    private final RolePermissionService service;

    RolePermissionController(RolePermissionService service) {
        this.service = service;
    }

    @GetMapping
    ResponseEntity<Configuration> configuration(@PathVariable long businessId,
            @AuthenticationPrincipal SessionUser owner) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.configuration(businessId, owner.id()));
    }

    @PutMapping("/{roleCode}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void save(@PathVariable long businessId, @PathVariable String roleCode,
            @AuthenticationPrincipal SessionUser owner, @RequestBody Selection selection) {
        service.save(businessId, roleCode, owner.id(), selection);
    }
}
