package io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper;

import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.RestClientResponseException;

/**
 * Uses the status of a failed <code>RestClient</code> or <code>RestTemplate</code> call for the own response. The library
 * does not use this by default, because the status is about the service that was called: a 401 of that service does not
 * mean that the client of this application has to log in again. Declare it as a bean to turn it on.
 */
public class RestClientResponseExceptionHttpResponseStatusFromExceptionMapper implements HttpResponseStatusFromExceptionMapper {
    @Override
    public boolean canExtractResponseStatus(Throwable exception) {
        return exception instanceof RestClientResponseException;
    }

    @Override
    public HttpStatusCode getResponseStatus(Throwable exception) {
        return ((RestClientResponseException) exception).getStatusCode();
    }
}
