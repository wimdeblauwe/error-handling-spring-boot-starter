# Error messages

> Override the message in the response, for exceptions and for validation errors.

Source: https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.3.0-SNAPSHOT/configuration/error-messages/

## Default behaviour

The library will output the `message` property of the Exception into the `message` JSON field by default.

For example:

```java
package com.company.application.user;

public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(UserId userId) {
        super("Could not find user with id " + userId);
    }
}
```

The response JSON has the `message` of the Exception:

```json
{
  "code": "USER_NOT_FOUND",
  "message": "Could not find user with id 123"
}
```

## General override

By using the `error.handling.messages` property, it is possible to globally set an error message for a certain exception or a certain validation annotation.

### Exceptions

Suppose you have this defined:

```properties
error.handling.messages.com.company.application.user.UserNotFoundException=The user was not found
```

The response JSON uses the configured override:

```json
{
  "code": "USER_NOT_FOUND",
  "message": "The user was not found"
}
```

This can also be used for exception types that are not part of your own application.

For example:

```properties
error.handling.messages.jakarta.validation.ConstraintViolationException=There was a validation failure.
```

Will output the following JSON:

```json
{
  "code": "VALIDATION_FAILED",
  "message": "There was a validation failure.",
  "fieldErrors": [
    {
      "code": "INVALID_SIZE",
      "property": "name",
      "message": "size must be between 10 and 2147483647",
      "rejectedValue": "",
      "path": "name"
    }
  ]
}
```

### Validation annotations

Suppose you have this defined:

```properties
error.handling.messages.NotBlank=The property should not be blank
```

Then the custom message is used for the field error:

```json
{
  "code": "VALIDATION_FAILED",
  "message": "Validation failed for object='exampleRequestBody'. Error count: 1",
  "fieldErrors": [
    {
      "code": "REQUIRED_NOT_BLANK",
      "property": "name",
      "message": "The property should not be blank",
      "rejectedValue": "",
      "path": "name"
    }
  ]
}
```

So you start with `error.handling.messages` and suffix with the name of the validation annotation used (`@NotBlank` in the above example).

## Field specific override

It is possible to configure a specific error message that only will be used for a combination of a field with a validation annotation.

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

If we would use `error.handling.messages.Pattern` for the override, then all `@Pattern` annotations in the whole application would use a different message.
If we want to only override this for fields that are named `password`, we can use:

```properties
error.handling.messages.password.Pattern=The password complexity rules are not met. A password must be 8 characters minimum.
```

This results in the custom error message in the response:

```json
{
  "code": "VALIDATION_FAILED",
  "message": "Validation failed for object='createUserRequestBody'. Error count: 1",
  "fieldErrors": [
    {
      "code": "REGEX_PATTERN_VALIDATION_FAILED",
      "property": "password",
      "message": "The password complexity rules are not met. A password must be 8 characters minimum.",
      "rejectedValue": "",
      "path": "password"
    }
  ]
}
```
