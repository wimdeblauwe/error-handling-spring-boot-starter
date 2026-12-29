# Filter exceptions

> Return the same error responses for exceptions thrown from servlet filters.

Source: https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.3.0-SNAPSHOT/exception-handling/filters/

By default, the library will not handle exceptions from custom filters.
Those are implementations of `jakarta.servlet.Filter`, usually subclasses of `org.springframework.web.filter.OncePerRequestFilter` in a Spring Boot application.

By setting this property to `true`, the library will handle those exceptions and return error responses just like is done for exceptions coming from controller methods:

```properties
error.handling.handle-filter-chain-exceptions=true
```
