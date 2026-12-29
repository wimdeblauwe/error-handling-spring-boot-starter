package io.github.wimdeblauwe.errorhandlingspringbootstarter;

/**
 * Declare beans of this type to send errors to another system, such as an error tracker or a metrics registry. They run
 * in the order of their {@link org.springframework.core.annotation.Order @Order}, after the error is logged. They are
 * also called for errors that are not logged.
 * <p>
 * Reporters run on the thread that handles the error, before the response is sent. Use your own executor for slow calls.
 * A reporter must not block in a WebFlux application.
 */
@FunctionalInterface
public interface ExceptionReporter {

    /**
     * Report the error. If this method throws something, that is logged and the next reporter is called. It has no
     * effect on the response.
     *
     * @param context  the exception that is being handled and the request it happened in
     * @param response the response for the client, with the changes of all customizers
     */
    void report(ErrorContext context, ApiErrorResponse response);
}
