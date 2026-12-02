package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.jspecify.annotations.Nullable;

public class ApiParameterError {
    private final String code;
    private final String parameter;
    @Nullable
    private final String message;
    @Nullable
    private final Object rejectedValue;

    public ApiParameterError(String code, String parameter, @Nullable String message, @Nullable Object rejectedValue) {
        this.code = code;
        this.parameter = parameter;
        this.message = message;
        this.rejectedValue = rejectedValue;
    }

    public String getCode() {
        return code;
    }

    public String getParameter() {
        return parameter;
    }

    @Nullable
    public String getMessage() {
        return message;
    }

    @Nullable
    public Object getRejectedValue() {
        return rejectedValue;
    }
}
