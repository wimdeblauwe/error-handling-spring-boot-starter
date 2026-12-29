package io.github.wimdeblauwe.errorhandlingspringbootstarter.handler;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.*;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorCodeMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorMessageMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.HttpStatusMapper;
import org.hibernate.validator.internal.engine.ConstraintViolationImpl;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.Objects;

/**
 * Class to handle {@link BindException} and {@link MethodArgumentNotValidException} exceptions. This is typically
 * used:
 * * when `@Valid` is used on {@link org.springframework.web.bind.annotation.RestController} method arguments.
 * * when `@Valid` is used on {@link org.springframework.web.bind.annotation.RestController} query parameters
 */
public class BindApiExceptionHandler extends AbstractApiExceptionHandler {

    private final ErrorHandlingProperties properties;

    public BindApiExceptionHandler(ErrorHandlingProperties properties,
                                   HttpStatusMapper httpStatusMapper,
                                   ErrorCodeMapper errorCodeMapper,
                                   ErrorMessageMapper errorMessageMapper) {
        super(httpStatusMapper, errorCodeMapper, errorMessageMapper);
        this.properties = properties;
    }

    @Override
    public boolean canHandle(ErrorContext context) {
        Throwable exception = context.exception();
        // BindingResult is a common interface between org.springframework.validation.BindException
        // and org.springframework.web.bind.support.WebExchangeBindException
        return exception instanceof BindingResult;
    }

    @Override
    public ApiErrorResponse handle(ErrorContext context) {
        Throwable exception = context.exception();
        BindingResult bindingResult = (BindingResult) exception;
        HttpStatusCode httpStatus = getHttpStatus(exception, HttpStatus.BAD_REQUEST);
        ApiErrorResponse.Builder response = ApiErrorResponse.builder(httpStatus, getErrorCode(exception))
                                                            .message(getMessage(exception, httpStatus, bindingResult));
        if (bindingResult.hasFieldErrors()) {
            bindingResult.getFieldErrors().stream()
                         .map(fieldError -> new ApiFieldError(getCode(fieldError),
                                                              fieldError.getField(),
                                                              getMessage(fieldError),
                                                              fieldError.getRejectedValue(),
                                                              getPath(fieldError)))
                         .forEach(response::fieldError);
        }

        if (bindingResult.hasGlobalErrors()) {
            bindingResult.getGlobalErrors().stream()
                         .map(globalError -> new ApiGlobalError(errorCodeMapper.getErrorCode(Objects.requireNonNull(globalError.getCode())),
                                                                errorMessageMapper.getErrorMessage(globalError.getCode(), globalError.getDefaultMessage())))
                         .forEach(response::globalError);
        }

        return response.build();
    }

    private String getCode(FieldError fieldError) {
        String code = fieldError.getCode();
        String fieldSpecificCode = fieldError.getField() + "." + code;
        return errorCodeMapper.getErrorCode(fieldSpecificCode, Objects.requireNonNull(code));
    }

    @Nullable
    private String getMessage(FieldError fieldError) {
        String code = fieldError.getCode();
        String fieldSpecificCode = fieldError.getField() + "." + code;
        return errorMessageMapper.getErrorMessage(fieldSpecificCode, Objects.requireNonNull(code), getDefaultMessage(fieldError));
    }

    @Nullable
    private String getDefaultMessage(FieldError fieldError) {
        boolean isTypeMismatch = fieldError.isBindingFailure() && TypeMismatchException.ERROR_CODE.equals(fieldError.getCode());
        if (isTypeMismatch && properties.getResponse().getIncludeMessage() != ErrorHandlingProperties.IncludeMessage.ALWAYS) {
            // The original message contains the names of Java classes
            return "could not be converted to the required type";
        }
        return fieldError.getDefaultMessage();
    }

    @Nullable
    private String getMessage(Throwable exception, HttpStatusCode httpStatus, BindingResult bindingResult) {
        return errorMessageMapper.getErrorMessage(exception, httpStatus,
                                                  "Validation failed for object='" + bindingResult.getObjectName() + "'. Error count: " + bindingResult.getErrorCount());
    }

    @Nullable
    private String getPath(FieldError fieldError) {
        if (!properties.getResponse().isIncludePath()) {
            return null;
        }

        String path = null;
        try {
            path = fieldError.unwrap(ConstraintViolationImpl.class)
                             .getPropertyPath()
                             .toString();
        } catch (RuntimeException runtimeException) {
            // only set a path if we have a ConstraintViolation
        }
        return path;
    }
}
