# Error codes

> Choose the code in the response, for exceptions and for validation errors.

Source: https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.4.0-SNAPSHOT/configuration/error-codes/

## Error code style

By default, the name of the `Exception` class, without its package and the `Exception` suffix, is converted to ALL_CAPS to be used as the `code` in the response.

If you like to use the plain full qualified name style for the codes, then specify this property:

```properties
error.handling.default-error-code-strategy=FULL_QUALIFIED_NAME
```

For a class called `UserNotFoundException`, the default style (`ALL_CAPS`) will result in the following JSON:

```json
{
  "code": "USER_NOT_FOUND",
  "message": "Could not find user with id 123"
}
```

Using `FULL_QUALIFIED_NAME`, the result will be:

```json
{
  "code": "com.company.application.user.UserNotFoundException",
  "message": "Could not find user with id 123"
}
```

## General override

If the default [error code style](#error-code-style) is not enough for what you need, you can set a code via the properties by using the full qualified name under the `error.handling.codes` key:

```properties
error.handling.codes.java.lang.IllegalArgumentException=ILLEGAL_ARGUMENT
```

Result:

```json
{
  "code": "ILLEGAL_ARGUMENT",
  "message": "argument was not as expected"
}
```

This is mostly useful for `Exception` types that are not under your own control (E.g. they are coming from a library that you use).
If you do have control, it is probably easier to use the [per class override](#per-class-override).

## Per class override

By adding the `@ResponseErrorCode` annotation as a class level annotation, it is possible to define the `code` that the response will be using.

Example:

```java
package com.company.application.user;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ResponseErrorCode;

@ResponseErrorCode("COULD_NOT_FIND_USER")
public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(UserId userId) {
        super("Could not find user with id " + userId);
    }
}
```

This results in this response:

```json
{
  "code": "COULD_NOT_FIND_USER",
  "message": "Could not find user with id 123"
}
```

## Validation error codes

The library has codes defined for all [jakarta.validation.constraints](https://docs.oracle.com/javaee/7/api/javax/validation/constraints/package-summary.html) annotations.
It is possible to override those via the `application.properties`.

The default `code` for `@Size` is `INVALID_SIZE`, but if you want to change this to `SIZE_REQUIREMENT_NOT_MET`, then define the following property:

```properties
error.handling.codes.Size=SIZE_REQUIREMENT_NOT_MET
```

If there is now a validation error for `@Size`, then the response body will have the custom code for the field error:

```json
{
  "code": "VALIDATION_FAILED",
  "message": "Validation failed for object='exampleRequestBody'. Error count: 1",
  "fieldErrors": [
    {
      "code": "SIZE_REQUIREMENT_NOT_MET",
      "property": "name",
      "message": "size must be between 10 and 2147483647",
      "rejectedValue": "",
      "path": "name"
    }
  ]
}
```

## Field specific validation error codes

It is possible to configure a specific error code that only will be used for a combination of a field with a validation annotation.

Suppose you add a regex to validate password rules:

```java
public class CreateUserRequestBody {
    @Pattern(regexp = ".{8,}")
    private String password;

    // getters and setters
}
```

By default, this error is in the response:

```json
{
  "code": "VALIDATION_FAILED",
  "message": "Validation failed for object='createUserRequestBody'. Error count: 1",
  "fieldErrors": [
    {
      "code": "REGEX_PATTERN_VALIDATION_FAILED",
      "property": "password",
      "message": "must match \".{8,}\"",
      "rejectedValue": "",
      "path": "password"
    }
  ]
}
```

If we would use `error.handling.codes.Pattern` for the override, then all `@Pattern` annotations in the whole application would use a different code.
If we want to only override this for fields that are named `password`, we can use:

```properties
error.handling.codes.password.Pattern=PASSWORD_COMPLEXITY_REQUIREMENTS_NOT_MET
```

This results in:

```json
{
  "code": "VALIDATION_FAILED",
  "message": "Validation failed for object='createUserRequestBody'. Error count: 1",
  "fieldErrors": [
    {
      "code": "PASSWORD_COMPLEXITY_REQUIREMENTS_NOT_MET",
      "property": "password",
      "message": "must match \".{8,}\"",
      "rejectedValue": "",
      "path": "password"
    }
  ]
}
```
