package io.github.wimdeblauwe.errorhandlingspringbootstarter.handler;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiErrorResponse;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiExceptionHandler;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

@Component //<.>
public class CustomExceptionApiExceptionHandler implements ApiExceptionHandler { //<.>
    @Override
    public boolean canHandle(ErrorContext context) {
        return context.exception() instanceof CustomException; //<.>
    }

    @Override
    public ApiErrorResponse handle(ErrorContext context) {
        CustomException customException = (CustomException) context.exception();

        Throwable cause = customException.getCause();
        Objects.requireNonNull(cause);
        Map<String, Object> nestedCause = new HashMap<>();
        nestedCause.put("code", "CAUSE");
        nestedCause.put("message", Objects.requireNonNull(cause.getMessage()));

        return ApiErrorResponse.builder(HttpStatus.INTERNAL_SERVER_ERROR, "MY_CUSTOM_EXCEPTION") //<.>
                               .message(customException.getMessage())
                               .property("cause", nestedCause) //<.>
                               .build();
    }
}
