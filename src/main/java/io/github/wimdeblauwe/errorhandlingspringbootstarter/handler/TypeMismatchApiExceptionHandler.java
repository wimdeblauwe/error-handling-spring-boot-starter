package io.github.wimdeblauwe.errorhandlingspringbootstarter.handler;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiErrorResponse;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorContext;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingProperties;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorCodeMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorMessageMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.HttpStatusMapper;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.ConversionNotSupportedException;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

public class TypeMismatchApiExceptionHandler extends AbstractApiExceptionHandler {
    private final ErrorHandlingProperties properties;

    public TypeMismatchApiExceptionHandler(ErrorHandlingProperties properties,
                                           HttpStatusMapper httpStatusMapper,
                                           ErrorCodeMapper errorCodeMapper,
                                           ErrorMessageMapper errorMessageMapper) {
        super(httpStatusMapper, errorCodeMapper, errorMessageMapper);
        this.properties = properties;
    }

    @Override
    public boolean canHandle(ErrorContext context) {
        Throwable exception = context.exception();
        return exception instanceof TypeMismatchException;
    }

    @Override
    public ApiErrorResponse handle(ErrorContext context) {
        Throwable exception = context.exception();
        HttpStatusCode httpStatus = getHttpStatus(exception, getDefaultHttpStatus(exception));
        ApiErrorResponse.Builder response = ApiErrorResponse.builder(httpStatus, getErrorCode(exception))
                                                            .message(getErrorMessage(exception, httpStatus));
        TypeMismatchException ex = (TypeMismatchException) exception;
        ErrorHandlingProperties.FieldNames fieldNames = properties.getResponse().getFieldNames();
        response.property(fieldNames.getProperty(), getPropertyName(ex));
        if (properties.getResponse().isIncludeRejectedValue()) {
            response.property(fieldNames.getRejectedValue(), ex.getValue());
        }
        response.property("expectedType", ex.getRequiredType() != null ? ex.getRequiredType().getName() : null);
        return response.build();
    }

    @Nullable
    private String getPropertyName(TypeMismatchException exception) {
        if (exception instanceof MethodArgumentTypeMismatchException methodArgumentTypeMismatchException) {
            return methodArgumentTypeMismatchException.getName();
        } else {
            return exception.getPropertyName();
        }
    }

    private static HttpStatus getDefaultHttpStatus(Throwable exception) {
        // There is no converter for the type, so no request can be valid. Spring also uses a 500 for this
        return exception instanceof ConversionNotSupportedException ? HttpStatus.INTERNAL_SERVER_ERROR : HttpStatus.BAD_REQUEST;
    }
}
