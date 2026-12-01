package com.fuelstation360.access.service;

import com.fuelstation360.access.dto.request.RolePermissionRequest.Selection;
import com.fuelstation360.access.dto.response.RolePermissionResponse.Configuration;

public interface RolePermissionService {
    Configuration configuration(long businessId, long actorId);
    void save(long businessId, String roleCode, long actorId, Selection selection);
}
