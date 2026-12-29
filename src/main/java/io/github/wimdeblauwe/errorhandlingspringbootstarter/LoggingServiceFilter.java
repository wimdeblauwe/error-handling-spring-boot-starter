package io.github.wimdeblauwe.errorhandlingspringbootstarter;

/**
 * Declare beans of this type to decide whether an exception should be logged. An exception is only logged if all beans
 * return <code>true</code>. They have no effect on the {@link ExceptionReporter} beans.
 */
@FunctionalInterface
public interface LoggingServiceFilter {

    /**
     * Determine if the exception should be logged. If this method throws an exception, that is logged and has the same
     * effect as returning <code>true</code>.
     *
     * @param errorResponse the response for the client
     * @param exception     the exception that is being handled
     * @return true if the exception should be logged, false otherwise
     */
    boolean shouldLogException(ApiErrorResponse errorResponse, Throwable exception);
}
