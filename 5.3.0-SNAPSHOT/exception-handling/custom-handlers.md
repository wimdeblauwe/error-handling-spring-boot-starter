# Custom exception handler

> Write your own ApiExceptionHandler when the configuration options are not enough.

Source: https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.3.0-SNAPSHOT/exception-handling/custom-handlers/

If the extensive [customization options](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.3.0-SNAPSHOT/configuration/http-status.md) are not enough, you can write your own `ApiExceptionHandler` implementation.

The contract that you need to implement is defined in the `io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiExceptionHandler` interface:

```java
package io.github.wimdeblauwe.errorhandlingspringbootstarter;

public interface ApiExceptionHandler {
    /**
     * Determine if this {@link ApiExceptionHandler} can handle the given {@link Throwable}.
     * It is guaranteed that this method is called first, and the {@link #handle(Throwable)} method
     * will only be called if this method returns <code>true</code>.
     *
     * @param exception the Throwable that needs to be handled
     * @return true if this handler can handle the Throwable, false otherwise.
     */
    boolean canHandle(Throwable exception);

    /**
     * Handle the given {@link Throwable} and return an {@link ApiErrorResponse} instance
     * that will be serialized to JSON and returned from the controller method that has
     * thrown the Throwable.
     *
     * @param exception the Throwable that needs to be handled
     * @return the non-null ApiErrorResponse
     */
    ApiErrorResponse handle(Throwable exception);
}
```

> **Note**
>
> There is also the `io.github.wimdeblauwe.errorhandlingspringbootstarter.handler.AbstractApiExceptionHandler` implementation that you can use as a base class.

## Example

As an example, imagine you want to add the first-level cause of an Exception.

The implementation could look something like this:

```java
package io.github.wimdeblauwe.errorhandlingspringbootstarter.handler;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiErrorResponse;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiExceptionHandler;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

@Component
public class CustomExceptionApiExceptionHandler implements ApiExceptionHandler {
    @Override
    public boolean canHandle(Throwable exception) {
        return exception instanceof CustomException;
    }

    @Override
    public ApiErrorResponse handle(Throwable exception) {
        CustomException customException = (CustomException) exception;

        ApiErrorResponse response = new ApiErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR,
                                                         "MY_CUSTOM_EXCEPTION",
                                                         Objects.requireNonNull(exception.getMessage()));
        Throwable cause = customException.getCause();
        Objects.requireNonNull(cause);
        Map<String, Object> nestedCause = new HashMap<>();
        nestedCause.put("code", "CAUSE");
        nestedCause.put("message", Objects.requireNonNull(cause.getMessage()));
        response.addErrorProperty("cause", nestedCause);

        return response;
    }
}
```

The highlighted lines:

1. Ensure your custom handler is added to the Spring context.
   Easiest is to just add the `@Component` annotation.
2. Implement the `ApiExceptionHandler` interface.
3. Check the exception type.
4. Create the `ApiErrorResponse` instance.
5. Use `addErrorProperty` to add custom fields to the response.

This will result in this JSON response:

```json
{
  "code": "MY_CUSTOM_EXCEPTION",
  "message": "parent exception message",
  "cause": {
    "code": "CAUSE",
    "message": "child IOException message"
  }
}
```
