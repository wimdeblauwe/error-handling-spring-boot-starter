package io.github.wimdeblauwe.errorhandlingspringbootstarter.handler;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiErrorResponse;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorContext;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorCodeMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorMessageMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.HttpStatusMapper;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.server.ServerErrorException;

import java.lang.reflect.Method;

public class ServerErrorExceptionHandler extends AbstractApiExceptionHandler {
    public ServerErrorExceptionHandler(HttpStatusMapper httpStatusMapper,
                                       ErrorCodeMapper errorCodeMapper,
                                       ErrorMessageMapper errorMessageMapper) {
        super(httpStatusMapper, errorCodeMapper, errorMessageMapper);
    }

    @Override
    public boolean canHandle(ErrorContext context) {
        Throwable exception = context.exception();
        return exception instanceof ServerErrorException;
    }

    @Override
    public ApiErrorResponse handle(ErrorContext context) {
        Throwable exception = context.exception();
        ServerErrorException ex = (ServerErrorException) exception;
        HttpStatusCode httpStatus = getHttpStatus(ex, HttpStatus.INTERNAL_SERVER_ERROR);
        ApiErrorResponse.Builder response = ApiErrorResponse.builder(httpStatus, getErrorCode(ex))
                                                            .message(getErrorMessage(ex, httpStatus));
        MethodParameter methodParameter = ex.getMethodParameter();
        if (methodParameter != null) {
            response.property("parameterName", methodParameter.getParameterName());
            response.property("parameterType", methodParameter.getParameterType().getSimpleName());
        }

        Method handlerMethod = ex.getHandlerMethod();
        if (handlerMethod != null) {
            response.property("methodName", handlerMethod.getName());
            response.property("methodClassName", handlerMethod.getDeclaringClass().getSimpleName());
        }

        return response.build();
    }
}
