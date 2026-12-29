package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorCodeMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorMessageMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.HttpStatusMapper;
import org.springframework.http.HttpStatusCode;

public class DefaultFallbackApiExceptionHandler implements FallbackApiExceptionHandler {

    private final HttpStatusMapper httpStatusMapper;
    private final ErrorCodeMapper errorCodeMapper;
    private final ErrorMessageMapper errorMessageMapper;

    public DefaultFallbackApiExceptionHandler(HttpStatusMapper httpStatusMapper,
                                              ErrorCodeMapper errorCodeMapper,
                                              ErrorMessageMapper errorMessageMapper) {
        this.httpStatusMapper = httpStatusMapper;
        this.errorCodeMapper = errorCodeMapper;
        this.errorMessageMapper = errorMessageMapper;
    }

    @Override
    public ApiErrorResponse handle(ErrorContext context) {
        Throwable exception = context.exception();
        HttpStatusCode httpStatus = httpStatusMapper.getHttpStatus(exception);
        return ApiErrorResponse.builder(httpStatus, errorCodeMapper.getErrorCode(exception))
                               .message(errorMessageMapper.getErrorMessage(exception, httpStatus))
                               .properties(ResponseErrorProperties.of(exception))
                               .build();
    }
}
