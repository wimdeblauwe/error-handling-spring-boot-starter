# JSON field names

> Rename the code, message and errors fields of the JSON response.

Source: https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.4.0-SNAPSHOT/configuration/json-field-names/

If the `code`, `message`, `fieldErrors`, `globalErrors` and/or `parameterErrors` field names are not to your liking, then you can customize those through properties.
For example:

```properties
error.handling.json-field-names.code=errorCode
error.handling.json-field-names.message=description
error.handling.json-field-names.field-errors=fieldFailures
error.handling.json-field-names.global-errors=classFailures
```

With these settings, a response will look similar to this:

```json
{
  "errorCode": "VALIDATION_FAILED",
  "description": "Validation failed for object='exampleRequestBody'. Error count: 4",
  "fieldFailures": [
    {
      "code": "INVALID_SIZE",
      "property": "name",
      "message": "size must be between 10 and 2147483647",
      "rejectedValue": "",
      "path": "name"
    }
  ],
  "classFailures": [
    {
      "code": "ValidCustomer",
      "message": "UserAlreadyExists"
    }
  ]
}
```

Use `error.handling.json-field-names.parameter-errors` to rename `parameterErrors`.
