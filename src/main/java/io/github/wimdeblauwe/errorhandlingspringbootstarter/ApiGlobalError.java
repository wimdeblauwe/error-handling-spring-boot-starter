package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.jspecify.annotations.Nullable;

public class ApiGlobalError {
    private final String code;
    @Nullable
    private final String message;

    public ApiGlobalError(String code, @Nullable String message) {
        this.code = code;
        this.message = message;
    }

    public String getCode() {
        return code;
    }

    @Nullable
    public String getMessage() {
        return message;
    }
}
