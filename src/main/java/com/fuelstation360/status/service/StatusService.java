package com.fuelstation360.status.service;

import com.fuelstation360.status.dto.response.StatusResponse;
import com.fuelstation360.status.mapper.DatabaseStatusMapper;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Service;
import org.springframework.web.ErrorResponseException;

@Service
public class StatusService {
    private final ObjectProvider<DatabaseStatusMapper> mapper;

    public StatusService(ObjectProvider<DatabaseStatusMapper> mapper) {
        this.mapper = mapper;
    }

    public StatusResponse status() {
        DatabaseStatusMapper database = mapper.getIfAvailable();
        if (database == null) {
            return new StatusResponse("up", "disabled");
        }
        try {
            database.ping();
            return new StatusResponse("up", "up");
        } catch (DataAccessException failure) {
            var problem = ProblemDetail.forStatusAndDetail(
                    HttpStatus.SERVICE_UNAVAILABLE, "The database connection is unavailable.");
            throw new ErrorResponseException(HttpStatus.SERVICE_UNAVAILABLE, problem, failure);
        }
    }
}
