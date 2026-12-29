# Introduction

> Consistent, configurable error responses for Spring Boot REST APIs.

Source: https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.3.0-SNAPSHOT/

## Goal

The goal of the project is to make it easy to have proper error responses for REST APIs built with Spring Boot.
Just like Spring Boot itself, it takes an opinionated approach to what the response body should look like in the case of an error.

With the library on the classpath, an exception thrown from a controller becomes a response like this:

```json
{
  "code": "USER_NOT_FOUND",
  "message": "Could not find user with id 123"
}
```

[Getting started](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.3.0-SNAPSHOT/getting-started.md) shows how to add it to your project.

## What you can do with it

- Set the [HTTP status](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.3.0-SNAPSHOT/configuration/http-status.md), [error code](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.3.0-SNAPSHOT/configuration/error-codes.md) and
  [message](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.3.0-SNAPSHOT/configuration/error-messages.md) of any exception, with an annotation or a property.
- Return the details of [validation errors](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.3.0-SNAPSHOT/exception-handling/validation.md): each field, its error code and the rejected value.
- Add [extra properties](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.3.0-SNAPSHOT/configuration/extra-properties.md) to the response.
- Return the standard [Problem Detail format](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.3.0-SNAPSHOT/guides/problem-detail.md) (RFC 9457) instead.
- Write your own [exception handler](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.3.0-SNAPSHOT/exception-handling/custom-handlers.md) when the configuration is not enough.

See [Properties](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.3.0-SNAPSHOT/reference/properties.md) for a list of all configuration properties.

## Support

If you have problems with the library, or you are missing a feature, feel free to create an
[issue on GitHub](https://github.com/wimdeblauwe/error-handling-spring-boot-starter/issues).
