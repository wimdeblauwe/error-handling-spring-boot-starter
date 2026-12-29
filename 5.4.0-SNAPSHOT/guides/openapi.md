# OpenAPI documentation

> Document the error responses of your endpoints in OpenAPI (Swagger).

Source: https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.4.0-SNAPSHOT/guides/openapi/

If your Spring Boot project uses [OpenAPI](https://www.openapis.org/) (Swagger) for API documentation, it is necessary to explicitly define the error response structure in the API documentation.

## Annotate your endpoints

To ensure that error responses are properly documented in Swagger, add the `@ApiResponse` annotation to your controller methods.
This annotation defines how error responses should be structured in the generated API documentation.

```java
@GetMapping("/{id}")
@ApiResponse(
    responseCode = "404",
    content = @Content(
        mediaType = "application/json",
        schema = @Schema(implementation = ApiErrorResponse.class)
    )
)
public ResponseEntity<String> getExample(@PathVariable String id) {
    // Your controller logic here
    return ResponseEntity.ok("Example response");
}
```

- `@ApiResponse(responseCode = "404", ...)` specifies that a _404 Not Found_ response should be documented.
- `@Content(mediaType = "application/json", schema = @Schema(implementation = ApiErrorResponse.class))` defines the response format and links it to the `ApiErrorResponse` class, ensuring consistent error documentation.
- `ApiErrorResponse.class` should be the class representing your standardized error structure.
