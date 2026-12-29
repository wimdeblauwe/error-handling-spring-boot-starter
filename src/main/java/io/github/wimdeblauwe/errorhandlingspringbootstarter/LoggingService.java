package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingProperties.LogDetail;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingProperties.Logging;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.logging.LogLevel;
import org.springframework.http.HttpStatusCode;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Logs the exceptions according to the logging properties and the {@link LoggingServiceFilter} beans.
 */
class LoggingService {
    private static final Logger LOGGER = LoggerFactory.getLogger(LoggingService.class);
    private final ErrorHandlingProperties properties;
    private final List<LoggingServiceFilter> filters;

    LoggingService(ErrorHandlingProperties properties, List<LoggingServiceFilter> filters) {
        this.properties = properties;
        this.filters = filters;
    }

    void logException(ApiErrorResponse errorResponse, Throwable exception) {
        if (!filters.stream().allMatch(filter -> shouldLogException(filter, errorResponse, exception))) {
            return;
        }

        HttpStatusCode httpStatus = errorResponse.getHttpStatus();
        Logging logging = properties.getLogging();
        LogDetail detail = findMostSpecific(logging.getDetailByException(), logging.getDetailByHttpStatus(), logging.getDetail(),
                                            LogDetail.MESSAGE, exception, httpStatus);
        LogLevel level = findMostSpecific(logging.getLevelByException(), logging.getLevelByHttpStatus(), logging.getLevel(),
                                          LogLevel.ERROR, exception, httpStatus);
        switch (detail) {
            case STACKTRACE -> doLogOnLogLevel(level, exception, true);
            case MESSAGE -> doLogOnLogLevel(level, exception, false);
            case NONE -> {
                // no-op
            }
        }
    }

    private static boolean shouldLogException(LoggingServiceFilter filter, ApiErrorResponse errorResponse, Throwable exception) {
        try {
            return filter.shouldLogException(errorResponse, exception);
        } catch (Exception e) {
            LOGGER.error("Logging service filter {} failed", filter.getClass().getName(), e);
            return true;
        }
    }

    /**
     * The order is: exception class, its superclasses if they are matched, 404, 40x, 4xx, the general setting and finally
     * the default of the library.
     */
    private <T> T findMostSpecific(Map<String, T> byException, Map<String, T> byHttpStatus, @Nullable T general, T defaultValue,
                                   Throwable exception, HttpStatusCode httpStatus) {
        for (Class<?> type = exception.getClass(); type != null; type = properties.isMatchSuperclasses() ? type.getSuperclass() : null) {
            T value = byException.get(type.getName());
            if (value != null) {
                return value;
            }
        }
        String status = String.valueOf(httpStatus.value());
        for (String key : List.of(status, status.replaceFirst("\\d$", "x"), status.replaceFirst("\\d\\d$", "xx"))) {
            T value = byHttpStatus.get(key);
            if (value != null) {
                return value;
            }
        }
        return general != null ? general : defaultValue;
    }

    private void doLogOnLogLevel(LogLevel logLevel, Throwable exception, boolean includeStacktrace) {
        if (includeStacktrace) {
            switch (logLevel) {
                case TRACE -> LOGGER.trace(exception.getMessage(), exception);
                case DEBUG -> LOGGER.debug(exception.getMessage(), exception);
                case INFO -> LOGGER.info(exception.getMessage(), exception);
                case WARN -> LOGGER.warn(exception.getMessage(), exception);
                case ERROR, FATAL -> LOGGER.error(exception.getMessage(), exception);
                case OFF -> {
                    // no-op
                }
            }
        } else {
            String message = getLogMessage(exception);
            switch (logLevel) {
                case TRACE -> LOGGER.trace(message);
                case DEBUG -> LOGGER.debug(message);
                case INFO -> LOGGER.info(message);
                case WARN -> LOGGER.warn(message);
                case ERROR, FATAL -> LOGGER.error(message);
                case OFF -> {
                    // no-op
                }
            }
        }
    }

    /**
     * The message of a binding exception contains the rejected values. Those can be passwords or personal data, so
     * they should not end up in the logging.
     */
    @Nullable
    private static String getLogMessage(Throwable exception) {
        if (exception instanceof BindingResult bindingResult) {
            String errors = bindingResult.getAllErrors().stream()
                                         .map(LoggingService::describeError)
                                         .collect(Collectors.joining(", "));
            return "Validation failed for object='%s'. Error count: %d [%s]"
                    .formatted(bindingResult.getObjectName(), bindingResult.getErrorCount(), errors)
                    .replaceAll("\\R", " ");
        }
        return exception.getMessage();
    }

    private static String describeError(ObjectError error) {
        if (error instanceof FieldError fieldError) {
            // The default message of a binding failure contains the value that could not be converted
            String message = fieldError.isBindingFailure() ? "could not be converted to the required type" : fieldError.getDefaultMessage();
            return "%s: %s (%s)".formatted(fieldError.getField(), message, fieldError.getCode());
        }
        return "%s (%s)".formatted(error.getDefaultMessage(), error.getCode());
    }
}
