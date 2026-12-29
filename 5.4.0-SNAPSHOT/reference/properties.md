# Properties

> All error.handling.* configuration properties with their defaults.

Source: https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.4.0-SNAPSHOT/reference/properties/

For the properties that take HTTP status codes, a fixed code like `500` can be used, or a range like `50x` or `5xx` is also possible.

| Property | Description | Default |
|---|---|---|
| `error.handling.enabled` | Allows to enable or disable the error handling. | `true` |
| `error.handling.exception-logging` | Allows to set how the exception should be logged. One of: `NO_LOGGING`, `MESSAGE_ONLY`, `WITH_STACKTRACE`. | `MESSAGE_ONLY` |
| `error.handling.full-stacktrace-classes` | Allows to specify a list of full qualified names of Exception classes that will always print a stack trace in the logging, regardless of the `error.handling.exception-logging` setting. See [Logging](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.4.0-SNAPSHOT/configuration/logging.md) for more info. | |
| `error.handling.full-stacktrace-http-statuses` | Allows to specify a list of HTTP error codes (or ranges) that will always print a stack trace in the logging, regardless of the `error.handling.exception-logging` setting. See [Logging](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.4.0-SNAPSHOT/configuration/logging.md) for more info. | |
| `error.handling.log-levels` | Allows to specify a map of HTTP error codes (or ranges) to log levels. This allows to specify for each HTTP error code on what log level the message (and stack trace) should be printed. See [Logging](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.4.0-SNAPSHOT/configuration/logging.md) for more info. | |
| `error.handling.default-error-code-strategy` | Determines how an Exception is converted into a `code` in case there is no `@ResponseErrorCode` present on the class. One of `FULL_QUALIFIED_NAME`, `ALL_CAPS`. | `ALL_CAPS` |
| `error.handling.http-status-in-json-response` | Boolean that allows to add a `status` field with the HTTP response code in the response JSON body. | `false` |
| `error.handling.http-statuses` | Allows to set the HttpStatus response code to use for the full qualified name of an `Exception`. | `HttpStatus.INTERNAL_SERVER_ERROR` is used for custom exceptions that have no specific response status set here. |
| `error.handling.codes` | Allows to set the code that should be used for the full qualified name of an `Exception` or the name of a validation annotation. | |
| `error.handling.messages` | Allows to set the message that should be used for the full qualified name of an `Exception` or the name of a validation annotation. | |
| `error.handling.search-super-class-hierarchy` | By default, only the exact full qualified name of an `Exception` is searched for when setting `error.handling.http-statuses`, `error.handling.codes` or `error.handling.messages`. When this is set to `true`, you can use any superclass from your `Exception` type as well. | `false` |
| `error.handling.json-field-names.code` | The field name that is used to serialize the `code` to JSON. | `code` |
| `error.handling.json-field-names.message` | The field name that is used to serialize the `message` to JSON. | `message` |
| `error.handling.json-field-names.field-errors` | The field name that is used to serialize the `fieldErrors` to JSON. | `fieldErrors` |
| `error.handling.json-field-names.global-errors` | The field name that is used to serialize the `globalErrors` to JSON. | `globalErrors` |
| `error.handling.json-field-names.parameter-errors` | The field name that is used to serialize the `parameterErrors` to JSON. | `parameterErrors` |
| `error.handling.add-path-to-error` | This property allows to remove the `path` property in the error response when set to `false`. | `true` |
| `error.handling.handle-filter-chain-exceptions` | Set this to `true` to have the library intercept any exception thrown from custom filters and also have the same error responses as exceptions thrown from controller methods. | `false` |
| `error.handling.use-problem-detail-format` | Set this to `true` to use the [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) [Problem Detail format](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.4.0-SNAPSHOT/guides/problem-detail.md) for error responses instead of the default format. | `false` |
| `error.handling.problem-detail-type-prefix` | The prefix to use for the `type` field in Problem Detail responses. This is typically a URL that serves as a namespace for the error types. | Empty string |
| `error.handling.problem-detail-convert-to-kebab-case` | When using Problem Detail format, this controls whether the error code is converted to kebab-case for the `type` field. For example, `USER_NOT_FOUND` would become `user-not-found`. | `true` |
