package com.investment.approval;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

final class ApiErrors {

    private ApiErrors() {}

    static ResponseStatusException badRequest(String reason) {
        return new ResponseStatusException(
            HttpStatus.BAD_REQUEST, reason);
    }

    static ResponseStatusException notFound() {
        return new ResponseStatusException(
            HttpStatus.NOT_FOUND, "Resource not found");
    }

    static ResponseStatusException forbidden(String reason) {
        return new ResponseStatusException(
            HttpStatus.FORBIDDEN, reason);
    }

    static ResponseStatusException conflict(String reason) {
        return new ResponseStatusException(
            HttpStatus.CONFLICT, reason);
    }
}