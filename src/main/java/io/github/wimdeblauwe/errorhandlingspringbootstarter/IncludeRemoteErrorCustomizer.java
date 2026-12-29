package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.springframework.util.StringUtils;

import java.util.*;

/**
 * Adds what another service returned to the response, if {@code error.handling.response.include-remote-error} is on. The
 * exception of the client can also be a cause of the exception that is handled.
 */
class IncludeRemoteErrorCustomizer implements ApiErrorResponseCustomizer {
    static final int MAX_BODY_LENGTH = 10_000;

    private final ErrorHandlingProperties properties;
    private final RemoteErrorReader reader;

    IncludeRemoteErrorCustomizer(ErrorHandlingProperties properties, RemoteErrorReader reader) {
        this.properties = properties;
        this.reader = reader;
    }

    @Override
    public void customize(ApiErrorResponse.Builder response, ErrorContext context) {
        if (properties.getResponse().isIncludeRemoteError()) {
            findRemoteError(context.exception())
                    .ifPresent(remoteError -> response.property(properties.getResponse().getFieldNames().getRemoteError(), toMap(remoteError)));
        }
    }

    private Optional<RemoteError> findRemoteError(Throwable exception) {
        Set<Throwable> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Throwable current = exception; current != null && visited.add(current); current = current.getCause()) {
            Optional<RemoteError> remoteError = reader.read(current);
            if (remoteError.isPresent()) {
                return remoteError;
            }
        }
        return Optional.empty();
    }

    private Map<String, Object> toMap(RemoteError remoteError) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", remoteError.httpStatus().value());
        String body = remoteError.body();
        if (body.length() > MAX_BODY_LENGTH) {
            result.put("body", StringUtils.truncate(body, MAX_BODY_LENGTH));
        } else if (!body.isBlank()) {
            result.put("body", reader.toJsonValue(body));
        }
        return result;
    }
}
