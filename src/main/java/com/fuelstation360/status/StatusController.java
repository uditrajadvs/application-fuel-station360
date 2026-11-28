package com.fuelstation360.status;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.ErrorResponseException;

@RestController
class StatusController {
    private final ObjectProvider<DatabaseStatusMapper> mapper;

    StatusController(ObjectProvider<DatabaseStatusMapper> mapper) {
        this.mapper = mapper;
    }

    @GetMapping("/api/v1/status")
    Status status() {
        DatabaseStatusMapper database = mapper.getIfAvailable();
        if (database == null) {
            return new Status("up", "disabled");
        }
        try {
            database.ping();
            return new Status("up", "up");
        } catch (DataAccessException failure) {
            var problem = ProblemDetail.forStatusAndDetail(
                    HttpStatus.SERVICE_UNAVAILABLE, "The database connection is unavailable.");
            throw new ErrorResponseException(HttpStatus.SERVICE_UNAVAILABLE, problem, failure);
        }
    }

    record Status(String api, String database) {}
}
