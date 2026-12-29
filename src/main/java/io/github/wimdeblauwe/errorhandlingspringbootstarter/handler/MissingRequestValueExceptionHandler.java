package io.github.wimdeblauwe.errorhandlingspringbootstarter.handler;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiErrorResponse;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorContext;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorCodeMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorMessageMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.HttpStatusMapper;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.bind.*;

public class MissingRequestValueExceptionHandler extends AbstractApiExceptionHandler {
    public MissingRequestValueExceptionHandler(HttpStatusMapper httpStatusMapper,
                                               ErrorCodeMapper errorCodeMapper,
                                               ErrorMessageMapper errorMessageMapper) {
        super(httpStatusMapper, errorCodeMapper, errorMessageMapper);
    }

    @Override
    public boolean canHandle(ErrorContext context) {
        Throwable exception = context.exception();
        return exception instanceof MissingRequestValueException;
    }

    @Override
    public ApiErrorResponse handle(ErrorContext context) {
        Throwable exception = context.exception();
        HttpStatusCode httpStatus = getHttpStatus(exception, getDefaultHttpStatus(exception));
        ApiErrorResponse.Builder response = ApiErrorResponse.builder(httpStatus, getErrorCode(exception))
                                                            .message(getErrorMessage(exception, httpStatus));
        if (exception instanceof MissingMatrixVariableException missingMatrixVariableException) {
            response.property("variableName", missingMatrixVariableException.getVariableName());
            addParameterInfo(response, missingMatrixVariableException.getParameter());
        } else if (exception instanceof MissingPathVariableException missingPathVariableException) {
            response.property("variableName", missingPathVariableException.getVariableName());
            addParameterInfo(response, missingPathVariableException.getParameter());
        } else if (exception instanceof MissingRequestCookieException missingRequestCookieException) {
            response.property("cookieName", missingRequestCookieException.getCookieName());
            addParameterInfo(response, missingRequestCookieException.getParameter());
        } else if (exception instanceof MissingRequestHeaderException missingRequestHeaderException) {
            response.property("headerName", missingRequestHeaderException.getHeaderName());
            addParameterInfo(response, missingRequestHeaderException.getParameter());
        } else if (exception instanceof MissingServletRequestParameterException missingServletRequestParameterException) {
            String parameterName = missingServletRequestParameterException.getParameterName();
            String parameterType = missingServletRequestParameterException.getParameterType();
            response.property("parameterName", parameterName);
            response.property("parameterType", parameterType);
        }
        return response.build();
    }

    private void addParameterInfo(ApiErrorResponse.Builder response, MethodParameter parameter) {
        response.property("parameterName", parameter.getParameterName());
        response.property("parameterType", parameter.getParameterType().getSimpleName());
    }

    private HttpStatus getDefaultHttpStatus(Throwable exception) {
        if (exception instanceof MissingPathVariableException) {
            return HttpStatus.INTERNAL_SERVER_ERROR;
        }
        return HttpStatus.BAD_REQUEST;
    }
}
