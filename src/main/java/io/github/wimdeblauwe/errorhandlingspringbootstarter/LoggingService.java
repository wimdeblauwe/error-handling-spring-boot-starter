package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingProperties.LogDetail;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingProperties.Logging;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.event.Level;
import org.slf4j.spi.LoggingEventBuilder;
import org.springframework.boot.logging.LogLevel;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;

import java.util.List;
import java.util.Map;

/**
 * Logs the exceptions according to the logging properties and the {@link LoggingServiceFilter} beans.
 */
class LoggingService {
    private static final Logger LOGGER = LoggerFactory.getLogger(LoggingService.class);
    private final ErrorHandlingProperties properties;
    private final List<LoggingServiceFilter> filters;
    private final LogMessageFactory logMessageFactory;

    LoggingService(ErrorHandlingProperties properties, List<LoggingServiceFilter> filters) {
        this.properties = properties;
        this.filters = filters;
        this.logMessageFactory = new LogMessageFactory(properties);
    }

    /**
     * @param errorResponse   the response that the client gets
     * @param handlerResponse the response before it was customized
     */
    void logException(ErrorContext context, ApiErrorResponse errorResponse, ApiErrorResponse handlerResponse) {
        Throwable exception = context.exception();
        if (!filters.stream().allMatch(filter -> shouldLogException(filter, errorResponse, exception))) {
            return;
        }

        HttpStatusCode httpStatus = errorResponse.getHttpStatus();
        Logging logging = properties.getLogging();
        boolean isServerError = httpStatus.is5xxServerError() && !isClientDisconnected(exception);
        LogDetail detail = findMostSpecific(logging.getDetailByException(), logging.getDetailByHttpStatus(), logging.getDetail(),
                                            isServerError ? LogDetail.STACKTRACE : LogDetail.MESSAGE, exception, httpStatus);
        LogLevel level = findMostSpecific(logging.getLevelByException(), logging.getLevelByHttpStatus(), logging.getLevel(),
                                          isServerError ? LogLevel.ERROR : LogLevel.WARN, exception, httpStatus);
        switch (detail) {
            case STACKTRACE -> log(level, context, errorResponse, handlerResponse, true);
            case MESSAGE -> log(level, context, errorResponse, handlerResponse, false);
            case NONE -> {
                // no-op
            }
        }
    }

    /**
     * A client that closed the connection before it had the whole response is not a problem of the server.
     */
    private static boolean isClientDisconnected(Throwable exception) {
        return exception instanceof AsyncRequestNotUsableException;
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

    private void log(LogLevel logLevel, ErrorContext context, ApiErrorResponse errorResponse, ApiErrorResponse handlerResponse,
                     boolean includeStacktrace) {
        Level level = switch (logLevel) {
            case TRACE -> Level.TRACE;
            case DEBUG -> Level.DEBUG;
            case INFO -> Level.INFO;
            case WARN -> Level.WARN;
            case ERROR, FATAL -> Level.ERROR;
            case OFF -> null;
        };
        if (level == null || !LOGGER.isEnabledForLevel(level)) {
            return;
        }
        LoggingEventBuilder event = LOGGER.atLevel(level)
                                          .addKeyValue("status", errorResponse.getHttpStatus().value())
                                          .addKeyValue("code", errorResponse.getCode())
                                          .addKeyValue("path", context.path());
        if (includeStacktrace) {
            event = event.setCause(context.exception());
        }
        event.log(logMessageFactory.create(context, errorResponse, handlerResponse, !includeStacktrace));
    }
}
