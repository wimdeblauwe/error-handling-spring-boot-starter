package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.springframework.http.HttpMethod;

import java.util.Locale;

/**
 * Creates an {@link ErrorContext} for tests where the request does not matter.
 */
public final class ErrorContexts {

    private ErrorContexts() {
    }

    public static ErrorContext contextOf(Throwable exception) {
        return ErrorContext.of(exception, HttpMethod.GET, "/test", Locale.ENGLISH);
    }
}
