package io.github.wimdeblauwe.errorhandlingspringbootstarter;

/**
 * The path that every error follows: find the handler, run the customizers, log the exception and call the reporters.
 */
public interface ErrorHandlingFacade {

    /**
     * Handle the exception of the given context.
     *
     * @param context the exception and the request it happened in
     * @return the response for the client
     */
    ApiErrorResponse handle(ErrorContext context);
}
