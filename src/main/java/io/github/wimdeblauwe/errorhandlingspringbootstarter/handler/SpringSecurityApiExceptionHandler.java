package io.github.wimdeblauwe.errorhandlingspringbootstarter.handler;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiErrorResponse;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorContext;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingProperties;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ResponseErrorProperties;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorCodeMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorMessageMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.HttpStatusMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.core.AuthenticationException;

/**
 * Handles all exceptions of Spring Security, including your own subclasses of {@link AuthenticationException} and
 * {@link AccessDeniedException}.
 */
public class SpringSecurityApiExceptionHandler extends AbstractApiExceptionHandler {

    public SpringSecurityApiExceptionHandler(ErrorHandlingProperties properties,
                                             HttpStatusMapper httpStatusMapper,
                                             ErrorCodeMapper errorCodeMapper,
                                             ErrorMessageMapper errorMessageMapper) {
        super(httpStatusMapper, errorCodeMapper, errorMessageMapper);
    }

    @Override
    public boolean canHandle(ErrorContext context) {
        Throwable exception = context.exception();
        return exception instanceof AuthenticationException || exception instanceof AccessDeniedException;
    }

    @Override
    public ApiErrorResponse handle(ErrorContext context) {
        Throwable exception = context.exception();
        // Not the status of the cause: a 404 for an unknown user would tell the client which users exist
        HttpStatusCode httpStatus = httpStatusMapper.getOwnHttpStatus(exception).orElse(getDefaultHttpStatus(exception));
        return ApiErrorResponse.builder(httpStatus, getErrorCode(exception))
                               .message(getErrorMessage(exception, httpStatus))
                               .properties(ResponseErrorProperties.of(exception))
                               .build();
    }

    private static HttpStatus getDefaultHttpStatus(Throwable exception) {
        if (exception instanceof AuthenticationServiceException) {
            // The credentials could not be checked, for example because the database is down. The client did nothing wrong
            return HttpStatus.INTERNAL_SERVER_ERROR;
        }
        return exception instanceof AuthenticationException ? HttpStatus.UNAUTHORIZED : HttpStatus.FORBIDDEN;
    }
}
