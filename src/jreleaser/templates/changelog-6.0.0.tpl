Version 6 has safer defaults, clearer logging, and a simpler way to customize the response. It needs Java 17 and Spring Boot 4.1 or 4.2.

> [!IMPORTANT]
> This version has breaking changes. Follow [Migrate from 5.x to 6.0](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/{{tagName}}/migrate-to-6/) to upgrade. It has all the changes, and a prompt to let your AI agent do the migration.

## Highlights

### Custom handlers with less code

Extend `TypedApiExceptionHandler` and only write what is special about your exception. The library fills in the status, the code and the message:

```java
@Component
public class PaymentFailedHandler extends TypedApiExceptionHandler<PaymentFailedException> {

    public PaymentFailedHandler() {
        super(PaymentFailedException.class);
    }

    @Override
    protected void customize(ApiErrorResponse.Builder response, PaymentFailedException exception) {
        response.httpStatus(HttpStatus.BAD_GATEWAY)
                .property("provider", exception.getProvider());
    }
}
```

An `ApiErrorResponseCustomizer` can now change the complete response too, and knows the exception and the request. See [Custom exception handler](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/{{tagName}}/exception-handling/custom-handlers/).

### The same response everywhere

Errors from servlet filters and Spring Security now use the same handlers, customizers, logging and format as errors from your controllers. You can turn it on with properties, without extra beans:

```properties
# Requests that Spring Security rejects
error.handling.servlet.handle-security-exceptions=true
# Exceptions from servlet filters
error.handling.servlet.handle-filter-exceptions=true
# Errors outside REST controllers, such as an unknown URL
error.handling.servlet.scope=all
```

See [Spring Security](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/{{tagName}}/exception-handling/spring-security/), [Servlet filter exceptions](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/{{tagName}}/exception-handling/filters/) and [Exceptions outside REST controllers](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/{{tagName}}/exception-handling/non-rest-controllers/) before you use them, for example if your application also has HTML pages.

### One clear log line per error

```text
GET /users/123 failed with 404 USER_NOT_FOUND: Could not find user with id 123 (UserNotFoundException)
```

You can set the level and the amount of detail in general, by HTTP status and by exception class. See [Logging](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/{{tagName}}/configuration/logging/).

### Failed calls to other services

A failed call with `RestClient`, `RestTemplate` or `WebClient` has its own code, `REMOTE_CALL_FAILED`. Use properties or a `RemoteErrorCustomizer` to choose another response. See [Calling other services](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/{{tagName}}/guides/calling-other-services/).

### Also new

- Send exceptions to an error tracker with an [`ExceptionReporter`](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/{{tagName}}/exception-handling/reporting/).
- Leave rejected values out of the response with `error.handling.response.include-rejected-value=false`, because they can be passwords or personal data.
- Change the name of every field in the response, and add extra properties to field, global and parameter errors.
- Problem Detail responses contain the error code.
- Responses have the headers of Spring's own exceptions, such as `Allow` for a 405.
- Settings for an exception class that does not exist give a warning at startup.

## Check these when you upgrade

- **Most properties have a new name.** The application does not start with the old names, and tells you what to use instead.
- **The message of a 5xx response is hidden**, because it can contain SQL or host names. Clients get the standard text, such as `Internal Server Error`. The original message is in the log.
- **5xx errors are logged with a stack trace on `ERROR`, all others on `WARN`.** Everything used to be one line on `ERROR`. The text of the line changed too, so check your alerts.
- **Settings and annotations of an exception class also apply to its subclasses.**
- **Some exceptions have another status.** For example, bad credentials give a 401 instead of a 400, and Spring's own exceptions keep their status instead of a 500.
- **Some generated codes changed**, such as `SQL_GRAMMAR` instead of `SQLGRAMMAR`.
- **Customizers, custom handlers and the Spring Security classes have a new API.** The compiler points at most of the places.

You can [go back to the old defaults](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/{{tagName}}/migrate-to-6/#go-back-to-the-old-defaults) for the logging, the messages and the subclasses.

## Bug fixes

- `@Order` on a `@Bean` method now counts for exception handlers.
- When an exception handler fails, the original exception is logged and the client gets the default response.
- Checked exceptions from customizers, for example in Kotlin, no longer hide the original exception.
- Validation errors about several parameters together are no longer missing from the response.
- The path of a violation outside a method is complete, for example when JPA validates an entity.
- Validation errors have the right code when the name of the method parameter is not known.
- A 500 is no longer logged twice in WebFlux.

**All commits:** https://github.com/wimdeblauwe/error-handling-spring-boot-starter/compare/{{previousTagName}}...{{tagName}}
