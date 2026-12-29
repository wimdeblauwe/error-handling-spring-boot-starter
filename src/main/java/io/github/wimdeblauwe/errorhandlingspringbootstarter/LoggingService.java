package io.github.wimdeblauwe.errorhandlingspringbootstarter;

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
        if (properties.getFullStacktraceClasses().contains(exception.getClass())) {
            logAccordingToRequestedLogLevel(httpStatus, exception, true);
        } else if (!properties.getFullStacktraceHttpStatuses().isEmpty()) {
            boolean alreadyLogged = logFullStacktraceIfNeeded(httpStatus, exception);
            if (!alreadyLogged) {
                doStandardFallbackLogging(httpStatus, exception);
            }
        } else {
            doStandardFallbackLogging(httpStatus, exception);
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

    @SuppressWarnings("NullAway")
    private void logAccordingToRequestedLogLevel(HttpStatusCode httpStatus, Throwable exception, boolean includeStacktrace) {
        String httpStatusValue = String.valueOf(httpStatus.value());
        Map<String, LogLevel> logLevels = properties.getLogLevels();
        if (logLevels.get(httpStatusValue) != null) {
            doLogOnLogLevel(logLevels.get(httpStatusValue), exception, includeStacktrace);
        } else if (logLevels.get(getStatusWithLastNumberAsWildcard(httpStatusValue)) != null) {
            doLogOnLogLevel(logLevels.get(getStatusWithLastNumberAsWildcard(httpStatusValue)), exception, includeStacktrace);
        } else if (logLevels.get(getStatusWithLastTwoNumbersAsWildcard(httpStatusValue)) != null) {
            doLogOnLogLevel(logLevels.get(getStatusWithLastTwoNumbersAsWildcard(httpStatusValue)), exception, includeStacktrace);
        } else {
            doLogOnLogLevel(LogLevel.ERROR, exception, includeStacktrace);
        }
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

    private void doStandardFallbackLogging(HttpStatusCode httpStatus, Throwable exception) {
        switch (properties.getExceptionLogging()) {
            case WITH_STACKTRACE -> logAccordingToRequestedLogLevel(httpStatus, exception, true);
            case MESSAGE_ONLY -> logAccordingToRequestedLogLevel(httpStatus, exception, false);
            case NO_LOGGING -> {
            }
        }
    }

    private boolean logFullStacktraceIfNeeded(HttpStatusCode httpStatus, Throwable exception) {
        String httpStatusValue = String.valueOf(httpStatus.value());
        if (properties.getFullStacktraceHttpStatuses().contains(httpStatusValue)) {
            logAccordingToRequestedLogLevel(httpStatus, exception, true);
            return true;
        } else if (properties.getFullStacktraceHttpStatuses().contains(getStatusWithLastNumberAsWildcard(httpStatusValue))) {
            logAccordingToRequestedLogLevel(httpStatus, exception, true);
            return true;
        } else if (properties.getFullStacktraceHttpStatuses().contains(getStatusWithLastTwoNumbersAsWildcard(httpStatusValue))) {
            logAccordingToRequestedLogLevel(httpStatus, exception, true);
            return true;
        }

        return false;
    }

    private static String getStatusWithLastTwoNumbersAsWildcard(String httpStatusValue) {
        return httpStatusValue.replaceFirst("\\d\\d$", "xx");
    }

    private static String getStatusWithLastNumberAsWildcard(String httpStatusValue) {
        return httpStatusValue.replaceFirst("\\d$", "x");
    }
}
