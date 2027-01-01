package io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingProperties;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

/**
 * This class contains the logic for getting the matching HTTP Status for the given {@link Throwable}.
 */
public class HttpStatusMapper {
    private static final Logger LOGGER = LoggerFactory.getLogger(HttpStatusMapper.class);

    private final ErrorHandlingProperties properties;
    private final List<HttpResponseStatusFromExceptionMapper> httpResponseStatusFromExceptionMapperList;

    public HttpStatusMapper(ErrorHandlingProperties properties,
                            List<HttpResponseStatusFromExceptionMapper> httpResponseStatusFromExceptionMapperList) {
        this.properties = properties;
        this.httpResponseStatusFromExceptionMapperList = httpResponseStatusFromExceptionMapperList;
    }

    public HttpStatusCode getHttpStatus(Throwable exception) {
        return getHttpStatus(exception, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    /**
     * Returns the HTTP status of the exception itself, or else the one of its cause, or else the given default.
     */
    public HttpStatusCode getHttpStatus(Throwable exception, HttpStatus defaultHttpStatus) {
        return getOwnHttpStatus(exception)
                .or(() -> findCauseWithHttpStatus(exception).flatMap(this::getOwnHttpStatus))
                .orElse(defaultHttpStatus);
    }

    /**
     * Returns the HTTP status of the exception itself: from the properties, from a {@link ResponseStatus} annotation or
     * from the instance. Its cause is not used.
     */
    public Optional<HttpStatusCode> getOwnHttpStatus(Throwable exception) {
        HttpStatusCode status = getHttpStatusFromPropertiesOrAnnotation(exception.getClass());
        if (status != null) {
            return Optional.of(status);
        }

        for (HttpResponseStatusFromExceptionMapper statusFromExceptionMapper : httpResponseStatusFromExceptionMapperList) {
            try {
                if (statusFromExceptionMapper.canExtractResponseStatus(exception)) {
                    return Optional.of(statusFromExceptionMapper.getResponseStatus(exception));
                }
            } catch (Exception e) {
                // Continue, so the exception we are handling is still logged and the client still gets a response
                LOGGER.error("HTTP status mapper {} failed", statusFromExceptionMapper.getClass().getName(), e);
            }
        }

        if (exception instanceof ErrorResponse errorResponse) {
            return Optional.of(errorResponse.getStatusCode());
        }

        if (RemoteCalls.isFailedCall(exception)) {
            return Optional.of(properties.getRemoteCalls().getHttpStatus());
        }

        return Optional.empty();
    }

    /**
     * Returns the cause that decides the HTTP status. It is empty if the exception itself has a status.
     */
    public Optional<Throwable> getCauseWithHttpStatus(Throwable exception) {
        return findCauseWithHttpStatus(exception).filter(cause -> getOwnHttpStatus(exception).isEmpty());
    }

    /**
     * Follows the <code>ResponseStatusExceptionResolver</code> of Spring: only a {@link ResponseStatus} annotation and a
     * {@link ResponseStatusException} count. A status in the properties for a general class such as
     * <code>IllegalArgumentException</code> should not decide the status of everything that it causes.
     */
    private Optional<Throwable> findCauseWithHttpStatus(Throwable exception) {
        Set<Throwable> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        visited.add(exception);
        for (Throwable cause = exception.getCause(); cause instanceof Exception && visited.add(cause); cause = cause.getCause()) {
            if ((cause instanceof ResponseStatusException || AnnotatedElementUtils.hasAnnotation(cause.getClass(), ResponseStatus.class))
                    && getOwnHttpStatus(cause).isPresent()) {
                return Optional.of(cause);
            }
        }
        return Optional.empty();
    }

    /**
     * Returns the HTTP status from the properties or from a {@link ResponseStatus} annotation. The status that the
     * exception itself might contain is not used, and neither is its cause.
     */
    public Optional<HttpStatusCode> getConfiguredHttpStatus(Throwable exception) {
        return Optional.ofNullable(getHttpStatusFromPropertiesOrAnnotation(exception.getClass()));
    }

    @Nullable
    private HttpStatusCode getHttpStatusFromPropertiesOrAnnotation(@Nullable Class<?> exceptionClass) {
        if (exceptionClass == null) {
            return null;
        }
        String exceptionClassName = exceptionClass.getName();
        if (properties.getHttpStatuses().containsKey(exceptionClassName)) {
            return properties.getHttpStatuses().get(exceptionClassName);
        }

        ResponseStatus responseStatus = AnnotatedElementUtils.getMergedAnnotation(exceptionClass, ResponseStatus.class);
        if (responseStatus != null) {
            return responseStatus.value();
        }

        if (properties.isMatchSuperclasses()) {
            return getHttpStatusFromPropertiesOrAnnotation(exceptionClass.getSuperclass());
        } else {
            return null;
        }
    }

}
