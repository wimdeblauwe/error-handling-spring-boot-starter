package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorCodeMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorMessageMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.HttpStatusMapper;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Base class for a handler of one type of exception, including its subclasses. Extend it and declare the subclass as a
 * bean. For example:
 *
 * <pre>
 *     &#64;Component
 *     public class PaymentFailedHandler extends TypedApiExceptionHandler&lt;PaymentFailedException&gt; {
 *
 *         public PaymentFailedHandler() {
 *             super(PaymentFailedException.class);
 *         }
 *
 *         &#64;Override
 *         protected void customize(ApiErrorResponse.Builder response, PaymentFailedException exception) {
 *             response.httpStatus(HttpStatus.BAD_GATEWAY)
 *                     .property("provider", exception.getProvider());
 *         }
 *     }
 * </pre>
 * <p>
 * A status, code or message from the properties, a <code>&#64;ResponseStatus</code> and a {@link ResponseErrorCode} on
 * the exception always win over what the handler sets.
 * <p>
 * If the response has a 5xx status in the end, then the message of the exception is replaced by the standard text of the
 * status, unless {@code error.handling.response.include-message} is <code>always</code>. A message that the handler sets
 * itself is always used.
 *
 * @param <T> the type of the exception
 */
public abstract class TypedApiExceptionHandler<T extends Throwable> implements ApiExceptionHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(TypedApiExceptionHandler.class);

    private final Class<T> exceptionType;
    @Nullable
    private Mappers mappers;

    protected TypedApiExceptionHandler(Class<T> exceptionType) {
        this.exceptionType = exceptionType;
    }

    /**
     * Spring calls this method, so subclasses don't need a constructor with the mappers.
     */
    @Autowired
    void setMappers(HttpStatusMapper httpStatusMapper, ErrorCodeMapper errorCodeMapper, ErrorMessageMapper errorMessageMapper) {
        this.mappers = new Mappers(httpStatusMapper, errorCodeMapper, errorMessageMapper);
    }

    @Override
    public boolean canHandle(ErrorContext context) {
        return exceptionType.isInstance(context.exception());
    }

    @Override
    public ApiErrorResponse handle(ErrorContext context) {
        if (mappers == null) {
            throw new IllegalStateException("%s must be a Spring bean. Call customize() to test it without Spring".formatted(getClass().getName()));
        }
        ApiErrorResponse defaultResponse = mappers.createDefaultResponse(context);
        ApiErrorResponse.Builder response = mappers.createBuilder(defaultResponse, context.exception());
        try {
            customize(response, exceptionType.cast(context.exception()));
        } catch (Exception e) {
            // Continue, so the exception we are handling is still logged and the client still gets a response
            LOGGER.error("Exception handler {} failed", getClass().getName(), e);
            return defaultResponse;
        }
        mappers.applyConfiguration(response, context.exception());
        return response.build();
    }

    /**
     * Change the response for the exception. If this method throws an exception, that exception is logged and none of
     * the changes are used.
     *
     * @param response  the response as the library creates it for an exception without a handler: it already has the
     *                  status, the code, the message and the {@link ResponseErrorProperty} values of the exception
     * @param exception the exception that is being handled
     */
    protected abstract void customize(ApiErrorResponse.Builder response, T exception);

    private record Mappers(HttpStatusMapper httpStatusMapper, ErrorCodeMapper errorCodeMapper,
                           ErrorMessageMapper errorMessageMapper) {

        ApiErrorResponse createDefaultResponse(ErrorContext context) {
            return new DefaultFallbackApiExceptionHandler(httpStatusMapper, errorCodeMapper, errorMessageMapper).handle(context);
        }

        /**
         * The handler gets the original message, also when the response will not contain it.
         */
        ApiErrorResponse.Builder createBuilder(ApiErrorResponse defaultResponse, Throwable exception) {
            return defaultResponse.toBuilder().originalMessage(errorMessageMapper.getOriginalErrorMessage(exception));
        }

        void applyConfiguration(ApiErrorResponse.Builder response, Throwable exception) {
            httpStatusMapper.getConfiguredHttpStatus(exception).ifPresent(response::httpStatus);
            errorCodeMapper.getConfiguredErrorCode(exception).ifPresent(response::code);
            if (response.hasOriginalMessage()) {
                // Only now, because the handler can change the status
                response.message(errorMessageMapper.getErrorMessage(exception, response.httpStatus()));
            } else {
                errorMessageMapper.getErrorMessageIfConfiguredInProperties(exception).ifPresent(response::message);
            }
        }
    }
}
