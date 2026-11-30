package com.fuelstation360.access;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import com.fuelstation360.auth.SessionUser;
import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@Profile("postgres")
@RestController
@RequestMapping("/api/v1/businesses/{businessId}/role-permissions")
class RolePermissionController {
    private final RolePermissionMapper mapper;

    RolePermissionController(RolePermissionMapper mapper) {
        this.mapper = mapper;
    }

    @GetMapping
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ResponseEntity<Configuration> configuration(@PathVariable long businessId,
            @AuthenticationPrincipal SessionUser owner) {
        if (mapper.ownedBusiness(businessId, owner.id()) == null) {
            throw unavailable();
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new Configuration(mapper.roles(), mapper.permissions(), mapper.grants(businessId)));
    }

    @PutMapping("/{roleCode}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void save(@PathVariable long businessId, @PathVariable String roleCode,
            @AuthenticationPrincipal SessionUser owner, @RequestBody Selection selection) {
        if (mapper.lockOwnedBusiness(businessId, owner.id()) == null) {
            throw unavailable();
        }
        Long roleId = mapper.lockRole(roleCode);
        if (roleId == null) {
            throw unavailable();
        }
        Set<String> available = mapper.permissions().stream().map(RolePermissionMapper.Permission::code)
                .collect(Collectors.toSet());
        List<String> requested = selection.permissionCodes();
        if (requested == null || requested.stream().anyMatch(Objects::isNull)
                || !available.containsAll(requested)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select permissions from the available catalog.");
        }
        List<String> codes = requested.stream().distinct().toList();
        mapper.revokeRemoved(businessId, roleId, codes);
        if (!codes.isEmpty()) {
            mapper.grantSelected(businessId, roleId, owner.id(), codes);
        }
    }

    private static ResponseStatusException unavailable() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Role permissions are unavailable.");
    }

    record Configuration(List<RolePermissionMapper.StaffRole> roles, List<RolePermissionMapper.Permission> permissions,
            List<RolePermissionMapper.Grant> grants) {}
    record Selection(List<String> permissionCodes) {}
}
