# Getting started

> Add the library to a Spring Boot project and see what it does by default.

Source: https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.3.0-SNAPSHOT/getting-started/

## Add the library to your project

The library is available on [Maven Central](https://mvnrepository.com/artifact/io.github.wimdeblauwe/error-handling-spring-boot-starter),
so it is easy to add the dependency to your project.

Maven:

```xml
<dependency>
    <groupId>io.github.wimdeblauwe</groupId>
    <artifactId>error-handling-spring-boot-starter</artifactId>
    <version>5.3.0-SNAPSHOT</version>
</dependency>
```

Gradle:

```groovy
implementation 'io.github.wimdeblauwe:error-handling-spring-boot-starter:5.3.0-SNAPSHOT'
```

> **Note**
>
> This library is intended to be used with a [Spring Boot](https://spring.io/projects/spring-boot) project.
> It will not work outside of a Spring Boot project.

## Default exception handling

By adding the library on the classpath, it will become active.
It registers an `@ControllerAdvice` bean in the context that will act if an exception is thrown from a `@RestController` method.

Suppose there is a custom Exception like this:

```java
package com.company.application.user;

public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(UserId userId) {
        super("Could not find user with id " + userId);
    }
}
```

When this `UserNotFoundException` is thrown from a controller method, the library will return a JSON response like this:

```json
{
  "code": "USER_NOT_FOUND",
  "message": "Could not find user with id 123"
}
```

The HTTP status code will be _500 Internal Server Error_.

Next to this quite simple default behaviour, there is special handling for some of the common Spring exceptions and there is an extensive amount of [customization options](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.3.0-SNAPSHOT/configuration/http-status.md) that should make this library a good fit for all of your error handling for REST controllers.

This works for `@RestController` classes that are [servlet based](https://docs.spring.io/spring-framework/docs/current/reference/html/web.html#spring-web) and for those that use [Spring WebFlux](https://docs.spring.io/spring-framework/docs/current/reference/html/web-reactive.html) (reactive).

## Validation exception handling

For some exceptions like [`MethodArgumentNotValidException`](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/web/bind/MethodArgumentNotValidException.html), [`ConstraintViolationException`](https://docs.oracle.com/javaee/7/api/javax/validation/ConstraintViolationException.html),... there is special handling and extra information is returned in the response.

For example, suppose you have this class:

```java
public class ExampleRequestBody {
    @Size(min = 10)
    private String name;
    @NotBlank
    private String favoriteMovie;

    // getters and setters
}
```

Which is used as a request body in a controller like this:

```java
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/example")
public class MyExampleController {

    @PostMapping
    public MyResponse doSomething(@Valid @RequestBody ExampleRequestBody requestBody ) {
        // ...
    }
}
```

When sending a JSON request body like this:

```json
{
    "name": "",
    "favoriteMovie": null
}
```

The validation fails, and the following JSON response will be returned:

```json
{
  "code": "VALIDATION_FAILED",
  "message": "Validation failed for object='exampleRequestBody'. Error count: 2",
  "fieldErrors": [
    {
      "code": "INVALID_SIZE",
      "property": "name",
      "message": "size must be between 10 and 2147483647",
      "rejectedValue": "",
      "path": "name"
    },
    {
      "code": "REQUIRED_NOT_BLANK",
      "property": "favoriteMovie",
      "message": "must not be blank",
      "rejectedValue": null,
      "path": "favoriteMovie"
    }
  ]
}
```

> **Note**
>
> If there are validation errors on the class level, they will be added in the response as `globalErrors`.

See [Validation](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.3.0-SNAPSHOT/exception-handling/validation.md) for all the cases that are supported.
