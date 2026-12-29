package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

class DefaultErrorHandlingFacade implements ErrorHandlingFacade {
    private static final Logger LOGGER = LoggerFactory.getLogger(DefaultErrorHandlingFacade.class);

    private final List<ApiExceptionHandler> handlers;
    private final FallbackApiExceptionHandler fallbackHandler;
    private final LoggingService loggingService;
    private final List<ApiErrorResponseCustomizer> responseCustomizers;
    private final List<ExceptionReporter> reporters;

    DefaultErrorHandlingFacade(List<ApiExceptionHandler> handlers, FallbackApiExceptionHandler fallbackHandler, LoggingService loggingService,
                               List<ApiErrorResponseCustomizer> responseCustomizers, List<ExceptionReporter> reporters) {
        this.handlers = handlers;
        this.fallbackHandler = fallbackHandler;
        this.loggingService = loggingService;
        this.responseCustomizers = responseCustomizers;
        this.reporters = reporters;
    }

    @Override
    public ApiErrorResponse handle(ErrorContext context) {
        ApiErrorResponse errorResponse = createResponse(context);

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

        loggingService.logException(errorResponse, context.exception());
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
