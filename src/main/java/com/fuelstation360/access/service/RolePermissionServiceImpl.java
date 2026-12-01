package com.fuelstation360.access.service;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import com.fuelstation360.access.dto.request.RolePermissionRequest.Selection;
import com.fuelstation360.access.dto.response.RolePermissionResponse.Configuration;
import com.fuelstation360.access.dto.response.RolePermissionResponse.Permission;
import com.fuelstation360.access.mapper.RolePermissionMapper;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Profile("postgres")
@Service
public class RolePermissionServiceImpl implements RolePermissionService {
    private final RolePermissionMapper mapper;

    public RolePermissionServiceImpl(RolePermissionMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Configuration configuration(long businessId, long actorId) {
        if (mapper.ownedBusiness(businessId, actorId) == null) {
            throw unavailable();
        }
        return new Configuration(mapper.roles(), mapper.permissions(), mapper.grants(businessId));
    }

    @Override
    @Transactional
    public void save(long businessId, String roleCode, long actorId, Selection selection) {
        if (mapper.lockOwnedBusiness(businessId, actorId) == null) {
            throw unavailable();
        }
        Long roleId = mapper.lockRole(roleCode);
        if (roleId == null) {
            throw unavailable();
        }
        Set<String> available = mapper.permissions().stream().map(Permission::code)
                .collect(Collectors.toSet());
        List<String> requested = selection.permissionCodes();
        if (requested == null || requested.stream().anyMatch(Objects::isNull)
                || !available.containsAll(requested)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select permissions from the available catalog.");
        }
        List<String> codes = requested.stream().distinct().toList();
        mapper.revokeRemoved(businessId, roleId, codes);
        if (!codes.isEmpty()) {
            mapper.grantSelected(businessId, roleId, actorId, codes);
        }
    }

    private static ResponseStatusException unavailable() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Role permissions are unavailable.");
    }
}
