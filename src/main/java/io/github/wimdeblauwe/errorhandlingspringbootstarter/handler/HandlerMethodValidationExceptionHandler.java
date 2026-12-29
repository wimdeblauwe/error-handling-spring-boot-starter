package io.github.wimdeblauwe.errorhandlingspringbootstarter.handler;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.*;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorCodeMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorMessageMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.HttpStatusMapper;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.BeanUtils;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import java.util.Collection;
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
        HttpStatusCode httpStatus = getHttpStatus(ex, HttpStatus.BAD_REQUEST);
        ApiErrorResponse.Builder response = ApiErrorResponse.builder(httpStatus, getErrorCode(ex))
                                                            .message(getErrorMessage(ex, httpStatus));
        var validationException = (HandlerMethodValidationException) ex;
        if (validationException.isForReturnValue()) {
            // The errors are about data of the server. The client can't do anything about them and should not see that data
            return response.build();
        }
        validationException.getParameterValidationResults().forEach(result -> addErrors(response, result));
        validationException.getCrossParameterValidationResults().forEach(error -> addGlobalError(response, error));
        return response.build();
    }

    private void addErrors(ApiErrorResponse.Builder response, ParameterValidationResult result) {
        // The errors of ParameterErrors are about the fields or the class of the argument, not about the argument itself
        String parameterName = result instanceof ParameterErrors ? null : result.getMethodParameter().getParameterName();
        for (MessageSourceResolvable error : result.getResolvableErrors()) {
            if (error instanceof FieldError fieldError) {
                addFieldError(response, fieldError);
            } else if (parameterName != null) {
                addParameterError(response, error, parameterName, result.getArgument());
            } else {
                addGlobalError(response, error);
            }
        }
    }

    private void addFieldError(ApiErrorResponse.Builder response, FieldError fieldError) {
        String code = Objects.requireNonNull(fieldError.getCode());
        String fieldSpecificCode = fieldError.getField() + "." + code;
        response.fieldError(new ApiFieldError(
                errorCodeMapper.getErrorCode(fieldSpecificCode, code),
                fieldError.getField(),
                errorMessageMapper.getErrorMessage(fieldSpecificCode, code, fieldError.getDefaultMessage()),
                fieldError.getRejectedValue(),
                null));
    }

    private void addParameterError(ApiErrorResponse.Builder response, MessageSourceResolvable error, String parameterName,
                                   @Nullable Object rejectedValue) {
        String code = getAnnotationName(error);
        if (code != null) {
            String parameterSpecificCode = parameterName + "." + code;
            response.parameterError(new ApiParameterError(
                    errorCodeMapper.getErrorCode(parameterSpecificCode, code),
                    parameterName,
                    errorMessageMapper.getErrorMessage(parameterSpecificCode, code, error.getDefaultMessage()),
                    isSimpleValue(rejectedValue) ? rejectedValue : null));
        }
    }

    private void addGlobalError(ApiErrorResponse.Builder response, MessageSourceResolvable error) {
        String code = getAnnotationName(error);
        if (code != null) {
            response.globalError(new ApiGlobalError(
                    errorCodeMapper.getErrorCode(code),
                    errorMessageMapper.getErrorMessage(code, error.getDefaultMessage())));
        }
    }

    @Nullable
    private static String getAnnotationName(MessageSourceResolvable error) {
        if (error instanceof ObjectError objectError) {
            return objectError.getCode();
        }
        // The last one is usually the annotation, but it is Max.int if the name of the parameter is not known
        String[] codes = error.getCodes();
        return codes != null && codes.length > 0 ? codes[codes.length - 1].split("\\.")[0] : null;
    }

    /**
     * An uploaded file can be invalid too, but it does not belong in the JSON of the response.
     */
    private static boolean isSimpleValue(@Nullable Object value) {
        if (value instanceof Collection<?> collection) {
            return collection.stream().allMatch(HandlerMethodValidationExceptionHandler::isSimpleValue);
        }
        return value == null || BeanUtils.isSimpleProperty(value.getClass());
    }
}
