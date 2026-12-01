package com.fuelstation360.auth.service;

import java.util.List;

import com.fuelstation360.auth.dto.response.AccessResponse.Business;
import com.fuelstation360.auth.mapper.AccessMapper;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BusinessAccessService {
    private final ObjectProvider<AccessMapper> mappers;

    public BusinessAccessService(ObjectProvider<AccessMapper> mappers) {
        this.mappers = mappers;
    }

    public List<Business> businesses(long userId) {
        return mappers.getObject().findAccessibleBusinesses(userId);
    }

    public Business business(long userId, long businessId) {
        Business result = mappers.getObject().findAccessibleBusiness(userId, businessId);
        if (result == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Business not available");
        }
        return result;
    }
}
