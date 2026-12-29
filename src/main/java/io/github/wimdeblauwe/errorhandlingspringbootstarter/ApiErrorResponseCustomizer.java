package io.github.wimdeblauwe.errorhandlingspringbootstarter;

/**
 * Declare beans of this type to change the response of every error. They run in the order of their
 * {@link org.springframework.core.annotation.Order @Order}.
 */
@FunctionalInterface
public interface ApiErrorResponseCustomizer {

    /**
     * Change the response. If this method throws an exception, the exception is logged and none of the changes of this
     * customizer are used.
     *
     * @param response the response, with the changes of the customizers that ran before this one
     * @param context  the exception that is being handled and the request it happened in
     */
    void customize(ApiErrorResponse.Builder response, ErrorContext context);
}
