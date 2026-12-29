package io.github.wimdeblauwe.errorhandlingspringbootstarter;

/**
 * Declare beans of this type to choose the status, the code or the message of the response when another service returned
 * an error. For example:
 *
 * <pre>
 *     &#64;Bean
 *     RemoteErrorCustomizer unknownCustomer() {
 *         return (response, remoteError) -&gt; remoteError.errorResponse()
 *                 .filter(error -&gt; error.getCode().equals("USER_NOT_FOUND"))
 *                 .ifPresent(error -&gt; response.httpStatus(HttpStatus.NOT_FOUND)
 *                                             .code("CUSTOMER_NOT_FOUND")
 *                                             .message("The customer does not exist"));
 *     }
 * </pre>
 * <p>
 * They run in the order of their {@link org.springframework.core.annotation.Order @Order}. They are not used if the call
 * failed without a response, if the application wraps the exception of the client in another one, or if an
 * {@link ApiExceptionHandler} of the application handles the exception.
 * <p>
 * A status, code or message for the exception class in the properties always wins over what the customizer sets.
 */
@FunctionalInterface
public interface RemoteErrorCustomizer {

    /**
     * Change the response. If this method throws an exception, that exception is logged and the client gets the response
     * without the changes of any {@link RemoteErrorCustomizer}.
     *
     * @param response    the response for the client of this application
     * @param remoteError what the other service returned
     */
    void customize(ApiErrorResponse.Builder response, RemoteError remoteError);
}
