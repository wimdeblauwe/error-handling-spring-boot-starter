package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.springframework.http.HttpMethod;

import java.util.Locale;
import java.util.Objects;

/**
 * The exception that is being handled, with the details of the request it happened in. It is the same for servlet
 * and reactive applications.
 */
public final class ErrorContext {
    private final Throwable exception;
    private final HttpMethod method;
    private final String path;
    private final Locale locale;

    private ErrorContext(Throwable exception, HttpMethod method, String path, Locale locale) {
        this.exception = Objects.requireNonNull(exception, "exception");
        this.method = Objects.requireNonNull(method, "method");
        this.path = Objects.requireNonNull(path, "path");
        this.locale = Objects.requireNonNull(locale, "locale");
    }

    /**
     * Creates a context. The library does this for every error; use it to test a handler or a customizer, or to
     * call the {@link ErrorHandlingFacade} yourself.
     */
    public static ErrorContext of(Throwable exception, HttpMethod method, String path, Locale locale) {
        return new ErrorContext(exception, method, path, locale);
    }

    /**
     * The exception that needs to be handled.
     */
    public Throwable exception() {
        return exception;
    }

    /**
     * The HTTP method of the request.
     */
    public HttpMethod method() {
        return method;
    }

    /**
     * The path of the request as the client sent it: it includes the context path, is not decoded and has no query
     * string.
     */
    public String path() {
        return path;
    }

    /**
     * The locale of the request.
     */
    public Locale locale() {
        return locale;
    }

    @Override
    public String toString() {
        return "ErrorContext[%s %s, locale=%s, exception=%s]".formatted(method, path, locale, exception.getClass().getName());
    }
}
