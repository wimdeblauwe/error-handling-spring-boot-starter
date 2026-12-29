package io.github.wimdeblauwe.errorhandlingspringbootstarter;

public interface ApiExceptionHandler {
    /**
     * Determine if this {@link ApiExceptionHandler} can handle the exception of the given {@link ErrorContext}.
     * It is guaranteed that this method is called first, and the {@link #handle(ErrorContext)} method
     * will only be called if this method returns <code>true</code>.
     *
     * @param context the exception that needs to be handled and the request it happened in
     * @return true if this handler can handle the exception, false otherwise.
     */
    boolean canHandle(ErrorContext context);

    /**
     * Handle the exception of the given {@link ErrorContext} and return an {@link ApiErrorResponse} instance
     * that will be serialized to JSON and returned to the client.
     *
     * @param context the exception that needs to be handled and the request it happened in
     * @return the non-null ApiErrorResponse
     */
    ApiErrorResponse handle(ErrorContext context);
}
