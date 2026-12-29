package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.HttpStatusMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.web.ErrorResponse;

import java.util.List;
import java.util.Optional;

class DefaultErrorHandlingFacade implements ErrorHandlingFacade {
    private static final Logger LOGGER = LoggerFactory.getLogger(DefaultErrorHandlingFacade.class);

    private final List<ApiExceptionHandler> handlers;
    private final FallbackApiExceptionHandler fallbackHandler;
    private final HttpStatusMapper httpStatusMapper;
    private final LoggingService loggingService;
    private final List<ApiErrorResponseCustomizer> responseCustomizers;
    private final List<ExceptionReporter> reporters;

    DefaultErrorHandlingFacade(List<ApiExceptionHandler> handlers, FallbackApiExceptionHandler fallbackHandler,
                               HttpStatusMapper httpStatusMapper, LoggingService loggingService,
                               List<ApiErrorResponseCustomizer> responseCustomizers, List<ExceptionReporter> reporters) {
        this.handlers = handlers;
        this.fallbackHandler = fallbackHandler;
        this.httpStatusMapper = httpStatusMapper;
        this.loggingService = loggingService;
        this.responseCustomizers = responseCustomizers;
        this.reporters = reporters;
    }

    @Override
    public ApiErrorResponse handle(ErrorContext context) {
        ApiErrorResponse handlerResponse = addHeaders(createResponse(context), context.exception());
        ApiErrorResponse errorResponse = handlerResponse;

        for (ApiErrorResponseCustomizer responseCustomizer : responseCustomizers) {
            try {
                // Each customizer gets its own builder, so the changes of one that fails halfway are not used
                ApiErrorResponse.Builder builder = errorResponse.toBuilder();
                responseCustomizer.customize(builder, context);
                errorResponse = builder.build();
            } catch (Exception e) {
                // Continue, so the exception we are handling is still logged and the client still gets a response.
                // Customizers in Kotlin can throw checked exceptions too
                LOGGER.error("Error response customizer {} failed", responseCustomizer.getClass().getName(), e);
            }
        }

        loggingService.logException(context, errorResponse, handlerResponse);
        report(context, errorResponse);

        return errorResponse;
    }

    private void report(ErrorContext context, ApiErrorResponse errorResponse) {
        for (ExceptionReporter reporter : reporters) {
            try {
                reporter.report(context, errorResponse);
            } catch (Throwable e) {
                // Also errors, such as a missing class in the library of an error tracker. The client still gets a response
                LOGGER.error("Exception reporter {} failed", reporter.getClass().getName(), e);
            }
        }
    }

    /**
     * Adds the headers that the exceptions of Spring contain, such as <code>Allow</code> for a 405. A header that the
     * handler set itself wins. The headers about the body are skipped, because the exception has a different body. If the
     * response has the status of the cause, then it also gets the headers of the cause.
     */
    private ApiErrorResponse addHeaders(ApiErrorResponse response, Throwable exception) {
        Throwable source = httpStatusMapper.getCauseWithHttpStatus(exception)
                                           .filter(cause -> httpStatusMapper.getOwnHttpStatus(cause).equals(Optional.of(response.getHttpStatus())))
                                           .orElse(exception);
        if (!(source instanceof ErrorResponse springResponse) || springResponse.getHeaders().isEmpty()) {
            return response;
        }
        HttpHeaders headers = HttpHeaders.copyOf(springResponse.getHeaders());
        headers.remove(HttpHeaders.CONTENT_TYPE);
        headers.remove(HttpHeaders.CONTENT_LENGTH);
        headers.putAll(response.getHeaders());
        return response.toBuilder().headers(headers).build();
    }

    private ApiErrorResponse createResponse(ErrorContext context) {
        for (ApiExceptionHandler handler : handlers) {
            boolean canHandle = false;
            try {
                canHandle = handler.canHandle(context);
                if (canHandle) {
                    return handler.handle(context);
                }
            } catch (Exception e) {
                // Continue, so the exception we are handling is still logged and the client still gets a response.
                // Handlers in Kotlin can throw checked exceptions too
                LOGGER.error("Exception handler {} failed", handler.getClass().getName(), e);
                if (canHandle) {
                    break;
                }
            }
        }
        return fallbackHandler.handle(context);
    }
}
