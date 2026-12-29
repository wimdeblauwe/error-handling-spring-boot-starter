package io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiErrorResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;

/**
 * Creates the {@link ResponseEntity} for an error, with the headers of the {@link ApiErrorResponse}. This is not up to
 * the {@link ServletResponseFactory}, so a factory of the application can't forget them.
 */
final class ResponseEntities {

    private ResponseEntities() {
    }

    static ResponseEntity<?> create(ServletResponseFactory responseFactory, ApiErrorResponse errorResponse) {
        ResponseEntity<?> entity = responseFactory.create(errorResponse);
        if (errorResponse.getHeaders().isEmpty()) {
            return entity;
        }
        HttpHeaders headers = new HttpHeaders();
        headers.putAll(errorResponse.getHeaders());
        // The factory is more specific
        headers.putAll(entity.getHeaders());
        return ResponseEntity.status(entity.getStatusCode()).headers(headers).body(entity.getBody());
    }
}
