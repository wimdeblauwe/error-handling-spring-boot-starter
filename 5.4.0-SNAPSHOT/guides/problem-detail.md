# Problem Detail format (RFC 9457)

> Return error responses in the standard Problem Detail format.

Source: https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.4.0-SNAPSHOT/guides/problem-detail/

The library supports the [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) Problem Detail format as an alternative to the default JSON response format.
When enabled, error responses will use the standardized Problem Detail structure and the `application/problem+json` content type.

## Enable the format

To enable Problem Detail format, set the following property:

```properties
error.handling.use-problem-detail-format=true
```

## Response format comparison

When Problem Detail format is disabled (default), the response looks like this:

```json
{
  "code": "USER_NOT_FOUND",
  "message": "Could not find user with id 123"
}
```

When Problem Detail format is enabled, the same error produces:

```json
{
  "type": "user-not-found",
  "title": "Not Found",
  "status": 404,
  "detail": "Could not find user with id 123"
}
```

The Problem Detail format is built like this:

| Problem Detail field | Description |
|---|---|
| `type` | Value of the `code` field (converted to kebab-case by default) |
| `detail` | Value of the `message` field |
| `title` | The HTTP status text (This is coming from Spring itself) |
| `status` | The numeric HTTP status code |

## Configure the type prefix

You can add a prefix to the `type` field to create fully qualified URIs.
This is useful for providing documentation links for your error types:

```properties
error.handling.use-problem-detail-format=true
error.handling.problem-detail-type-prefix=https://api.example.com/errors/
```

With this configuration, the response becomes:

```json
{
  "type": "https://api.example.com/errors/user-not-found",
  "title": "Not Found",
  "status": 404,
  "detail": "Could not find user with id 123"
}
```

## Disable kebab-case conversion

By default, error codes are converted to kebab-case for the `type` field (e.g., `USER_NOT_FOUND` becomes `user-not-found`).
To preserve the original error code format, disable the conversion:

```properties
error.handling.use-problem-detail-format=true
error.handling.problem-detail-convert-to-kebab-case=false
```

Result:

```json
{
  "type": "USER_NOT_FOUND",
  "title": "Not Found",
  "status": 404,
  "detail": "Could not find user with id 123"
}
```

## Validation errors

Validation errors include `fieldErrors`, `globalErrors` and `parameterErrors` as additional properties in the Problem Detail response:

```json
{
  "type": "validation-failed",
  "title": "Bad Request",
  "status": 400,
  "detail": "Validation failed for object='exampleRequestBody'. Error count: 2",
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

## Custom properties

Custom properties added via [`@ResponseErrorProperty`](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.4.0-SNAPSHOT/configuration/extra-properties.md) are included in the Problem Detail response:

```java
@ResponseStatus(HttpStatus.CONFLICT)
@ResponseErrorCode("OPTIMISTIC_LOCKING_ERROR")
public class OptimisticLockingException extends RuntimeException {

    @ResponseErrorProperty
    private final String identifier;

    @ResponseErrorProperty
    private final String persistentClassName;

    // constructor and getters
}
```

With the type prefix configured, the response would be:

```json
{
  "type": "https://api.example.com/errors/optimistic-locking-error",
  "title": "Conflict",
  "status": 409,
  "detail": "Object of class [com.example.user.User] with identifier [1]: optimistic locking failed",
  "identifier": "1",
  "persistentClassName": "com.example.user.User"
}
```
