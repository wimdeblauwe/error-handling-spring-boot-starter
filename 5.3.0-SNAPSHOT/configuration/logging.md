# Logging

> Choose which exceptions are logged, with or without stack trace, and on what level.

Source: https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.3.0-SNAPSHOT/configuration/logging/

The library will log a single line to the configured logging output for each Exception that is handled.
This behaviour can be changed to log either nothing at all (`NO_LOGGING`), or to log full stack traces (`WITH_STACKTRACE`) via the `error.handling.exception-logging` property.

## Stack traces for some exceptions

If you want to keep logging minimal, but still have a full stacktrace for some exceptions, then you can use the `error.handling.full-stacktrace-classes` property like this:

```properties
error.handling.exception-logging=MESSAGE_ONLY
error.handling.full-stacktrace-classes[0]=java.lang.NullPointerException
error.handling.full-stacktrace-classes[1]=org.springframework.http.converter.HttpMessageNotReadableException
```

With this configuration, all exceptions will have a single log line in the logging output, but `NullPointerException` and `HttpMessageNotReadableException` will have full stack traces printed.

> **Note**
>
> Only the exact matches of the listed classes are used, not the subclasses of the specified classes.

## Stack traces for some HTTP statuses

Another way to have additional logging is to specify a list of HTTP return codes that you want full stack traces for:

```properties
error.handling.full-stacktrace-http-statuses[0]=5xx
error.handling.full-stacktrace-http-statuses[1]=403
```

This configuration will print a full stack trace for all errors in the 5xx range and for the exact 403 error code.

> **Note**
>
> The logging that is done on the response codes is _additional_ to the logging done on the exception type.
> You might want to only enable one of the two to avoid double stack traces.

## Log levels

It is also possible to define on what log level the exception message (and the stacktrace if enabled) should be printed.
By default, everything is printed on ERROR, but using the `error.handling.log-levels` property, this can be changed.

```properties
error.handling.log-levels.400=DEBUG
error.handling.log-levels.401=INFO
error.handling.log-levels.5xx=ERROR
```

With this configuration, 400 Bad Request will be printed on DEBUG level.
401 Unauthorized will be printed on INFO.
Finally, all status codes in the 5xx range will be printed on ERROR.

## Filter logging

If you like to filter certain exceptions from being logged (while you still want the exception handling to happen), then you can declare a bean of type `io.github.wimdeblauwe.errorhandlingspringbootstarter.LoggingServiceFilter`:

```java
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiErrorResponse;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.LoggingServiceFilter;
import org.springframework.stereotype.Component;

@Component
public class MyLoggingServiceFilter implements LoggingServiceFilter {
    @Override
    public boolean shouldLogException(ApiErrorResponse errorResponse,
                                      Throwable exception) {
        if( exception instanceof SomeException ) {
            return false;
        }
        return true;
    }
}
```
