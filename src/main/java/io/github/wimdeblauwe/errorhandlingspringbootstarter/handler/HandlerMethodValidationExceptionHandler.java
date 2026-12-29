package io.github.wimdeblauwe.errorhandlingspringbootstarter.handler;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiErrorResponse;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiFieldError;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiGlobalError;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorContext;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorCodeMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorMessageMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.HttpStatusMapper;
import org.jspecify.annotations.Nullable;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import java.util.List;
import java.util.Objects;

public class HandlerMethodValidationExceptionHandler extends AbstractApiExceptionHandler {

    public HandlerMethodValidationExceptionHandler(HttpStatusMapper httpStatusMapper,
                                                   ErrorCodeMapper errorCodeMapper,
                                                   ErrorMessageMapper errorMessageMapper) {

        super(httpStatusMapper, errorCodeMapper, errorMessageMapper);
    }

    @Override
    public boolean canHandle(ErrorContext context) {
        Throwable exception = context.exception();
        return exception instanceof HandlerMethodValidationException;
    }

    @Override
    public ApiErrorResponse handle(ErrorContext context) {
        Throwable ex = context.exception();
        // The exception itself has status 500 for an invalid return value, and 400 for invalid arguments
        ApiErrorResponse.Builder response = ApiErrorResponse.builder(getHttpStatus(ex, HttpStatus.BAD_REQUEST), getErrorCode(ex))
                                                            .message(getErrorMessage(ex));
        var validationException = (HandlerMethodValidationException) ex;
        if (validationException.isForReturnValue()) {
            // The errors are about data of the server. The client can't do anything about them and should not see that data
            return response.build();
        }
        validationException.getParameterValidationResults().forEach(result -> {
            // The errors of ParameterErrors are about the fields or the class of the argument, not about the argument itself
            String parameterName = result instanceof ParameterErrors ? null : result.getMethodParameter().getParameterName();
            result.getResolvableErrors().forEach(error -> addError(response, error, parameterName));
        });

        return response.build();
    }

    private void addError(ApiErrorResponse.Builder response, MessageSourceResolvable error, @Nullable String parameterName) {
        if (error instanceof FieldError fieldError) {
            String code = Objects.requireNonNull(fieldError.getCode());
            String fieldSpecificCode = fieldError.getField() + "." + code;
            response.fieldError(new ApiFieldError(
                    errorCodeMapper.getErrorCode(fieldSpecificCode, code),
                    fieldError.getField(),
                    errorMessageMapper.getErrorMessage(fieldSpecificCode, code, fieldError.getDefaultMessage()),
                    fieldError.getRejectedValue(),
                    null));
        } else {
            String[] codes = error.getCodes();
            if (codes != null && codes.length > 0) {
                String code = codes[codes.length - 1];
                List<String> parameterSpecificCodes = parameterName != null ? List.of(parameterName + "." + code) : List.of();
                response.globalError(new ApiGlobalError(
                        errorCodeMapper.getErrorCode(parameterSpecificCodes, code),
                        errorMessageMapper.getErrorMessage(parameterSpecificCodes, code, error.getDefaultMessage())));
            }
        }
    }
}
