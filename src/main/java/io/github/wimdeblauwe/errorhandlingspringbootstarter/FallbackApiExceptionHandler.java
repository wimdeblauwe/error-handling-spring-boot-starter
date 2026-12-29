package io.github.wimdeblauwe.errorhandlingspringbootstarter;

/**
 * Handles the exceptions that no {@link ApiExceptionHandler} can handle.
 */
public interface FallbackApiExceptionHandler {
    ApiErrorResponse handle(ErrorContext context);
}
