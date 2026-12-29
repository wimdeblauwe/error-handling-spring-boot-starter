# HTTP response status

> Set the HTTP status of the response with an annotation, a property or from the exception itself.

Source: https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.3.0-SNAPSHOT/configuration/http-status/

The library uses _500 Internal Server Error_ as HTTP response code by default, just like Spring Boot does.

## Via `@ResponseStatus`

To set a specific status code, you can use `@ResponseStatus`, which is also standard Spring Boot behaviour.
The library will honor what is set there.

Example:

```java
package com.company.application.user;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(UserId userId) {
        super("Could not find user with id " + userId);
    }
}
```

The class level annotation specifies the HTTP response status.

## Via properties

Use the `error.handling.http-statuses` property to set the HTTP response status without adding an annotation to the sources of the Exception class itself.
This is mostly useful if you don't control the sources of the Exception.

For example:

```properties
error.handling.http-statuses.java.lang.IllegalArgumentException=bad_request
```

By setting this, any `IllegalArgumentException` that happens will have a _400 Bad Request_ response code.
The values are the enum values from [`org.springframework.http.HttpStatus`](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/http/HttpStatus.html).

## From the exception instance

Some exception classes like [`ResponseStatusException`](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/web/server/ResponseStatusException.html) or [`RestClientResponseException`](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/web/client/RestClientResponseException.html) contain the wanted response status.
The library will automatically use that response status in the returned response.

As an example, when a `MethodNotAllowedException` is thrown, this is the resulting JSON:

```json
{
  "code": "METHOD_NOT_ALLOWED",
  "message": "405 METHOD_NOT_ALLOWED \"Request method 'OPTIONS' not supported\""
}
```

and the response code will be _405 Method Not Allowed_.

> **Tip**
>
> This mechanism is extensible. If you have an exception class that contains the response status, then you can create a bean that implements `io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.HttpResponseStatusFromExceptionMapper` to have the library automatically extract the response status from the exception.
>
> ```java
> import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.HttpResponseStatusFromExceptionMapper;
> import org.springframework.http.HttpStatusCode;
> import org.springframework.stereotype.Component;
>
> @Component
> class CustomHttpResponseStatusFromExceptionMapper implements HttpResponseStatusFromExceptionMapper {
>
>   @Override
>   public boolean canExtractResponseStatus(Throwable exception) {
>     return exception instanceof MyCustomHttpResponseStatusException;
>   }
>
>   @Override
>   public HttpStatusCode getResponseStatus(Throwable exception) {
>     return ((MyCustomHttpResponseStatusException) exception).getHttpStatusCode();
>   }
> }
> ```

## Add the status to the JSON response

It is possible to add the HTTP response status in the JSON response payload itself as well.
This is not the case by default.
To enable this, set the following property:

```properties
error.handling.http-status-in-json-response=true
```

The resulting JSON response will now be:

```json
{
  "status": 404,
  "code": "USER_NOT_FOUND",
  "message": "Could not find user with id 123"
}
```
