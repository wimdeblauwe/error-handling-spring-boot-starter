package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;

import java.util.Optional;

/**
 * The error response of another service, that was called with <code>RestClient</code>, <code>RestTemplate</code>,
 * <code>WebClient</code> or an HTTP interface that uses one of those.
 */
public interface RemoteError {

    /**
     * The exception of the client, such as a <code>RestClientResponseException</code> or a
     * <code>WebClientResponseException</code>.
     */
    Throwable exception();

    /**
     * The status that the other service returned.
     */
    HttpStatusCode httpStatus();

    /**
     * The headers that the other service returned.
     */
    HttpHeaders headers();

    /**
     * The body that the other service returned, or an empty string if there was none.
     */
    String body();

    /**
     * The body as the response of this library, with the status that the other service returned. Both response formats are
     * supported. It is empty if the body is something else, for example because the other service does not use this
     * library. The other service has to use the same <code>error.handling.response.field-names</code>.
     */
    Optional<ApiErrorResponse> errorResponse();

    /**
     * The JSON body as an object of the given type. Use this for a service that does not use this library. It is empty if
     * there is no body or if it can't be converted.
     */
    <T> Optional<T> bodyAs(Class<T> type);
}
