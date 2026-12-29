package io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorContext;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpMethod;

import java.util.Locale;

/**
 * Creates the {@link ErrorContext} for a servlet request.
 */
final class ServletErrorContexts {

    private ServletErrorContexts() {
    }

    static ErrorContext create(Throwable exception, HttpServletRequest request, Locale locale) {
        return ErrorContext.of(exception, HttpMethod.valueOf(request.getMethod()), request.getRequestURI(), locale);
    }
}
