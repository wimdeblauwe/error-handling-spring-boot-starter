# Extra properties in the response

> Add properties of an exception, or properties of your own, to the JSON response.

Source: https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.4.0-SNAPSHOT/configuration/extra-properties/

It is possible to add extra properties in the JSON response by using the `@ResponseErrorProperty` annotation in your custom Exception class.

## Annotate a method

This example annotates the `getUserId()` method with `@ResponseErrorProperty` so that the return value of the method is added to the JSON response:

```java
@ResponseStatus(HttpStatus.NOT_FOUND)
@ResponseErrorCode("USER_NOT_FOUND")
public class UserNotFoundException extends RuntimeException {

    private final UserId userId;

    public UserNotFoundException(UserId userId) {
        super(String.format("Could not find user with id %s", userId));
        this.userId = userId;
    }

    @ResponseErrorProperty
    public String getUserId() {
        return userId.getValue();
    }
}
```

The resulting response:

```json
{
  "code": "USER_NOT_FOUND",
  "message": "Could not find user with id UserId{id=8c7fb13c-0924-47d4-821a-36f73558c898}",
  "userId": "8c7fb13c-0924-47d4-821a-36f73558c898"
}
```

## Annotate a field

This example annotates the `userId` field with `@ResponseErrorProperty` so that the value of the field is added to the JSON response:

```java
@ResponseStatus(HttpStatus.NOT_FOUND)
@ResponseErrorCode("USER_NOT_FOUND")
public class UserNotFoundException extends RuntimeException {

    @ResponseErrorProperty
    private final UserId userId;

    public UserNotFoundException(UserId userId) {
        super(String.format("Could not find user with id %s", userId));
        this.userId = userId;
    }
}
```

The resulting response:

```json
{
  "code": "USER_NOT_FOUND",
  "message": "Could not find user with id UserId{id=8c7fb13c-0924-47d4-821a-36f73558c898}",
  "userId": "8c7fb13c-0924-47d4-821a-36f73558c898"
}
```

> **Note**
>
> The annotated field can be `public` or `private`.

## Override the property name

It is also possible to override the property name that will be used in the response by using the `value` argument of the annotation.

```java
@ResponseStatus(HttpStatus.NOT_FOUND)
@ResponseErrorCode("USER_NOT_FOUND")
public class UserNotFoundException extends RuntimeException {

    ...

    @ResponseErrorProperty("id")
    public String getUserId() {
        return userId.asString();
    }
}
```

The resulting response:

```json
{
  "code": "USER_NOT_FOUND",
  "message": "Could not find user with id UserId{id=8c7fb13c-0924-47d4-821a-36f73558c898}",
  "id": "8c7fb13c-0924-47d4-821a-36f73558c898"
}
```

## Null handling

If a property or method that is annotated with `@ResponseErrorProperty` returns `null`, then the JSON output will not contain the property by default.
If you do want it in the output, set `includeIfNull` to `true` on the annotation:

```java
@ResponseStatus(HttpStatus.NOT_FOUND)
@ResponseErrorCode("USER_NOT_FOUND")
public class UserNotFoundException extends RuntimeException {

    private final UserId userId;

    public UserNotFoundException(UserId userId) {
        super(String.format("Could not find user with id %s", userId));
        this.userId = userId;
    }

    @ResponseErrorProperty(includeIfNull=true)
    public String getUserId() {
        return userId.asString();
    }
}
```

The resulting response when the method returns `null`:

```json
{
  "code": "USER_NOT_FOUND",
  "message": "Could not find user with id UserId{id=8c7fb13c-0924-47d4-821a-36f73558c898}",
  "userId": null
}
```

## Customize every response

The previous methods can only be used if you have access to the source code of the exception class.
If you want to add some property globally for all exceptions, also those from libraries you import, then you can implement an `ApiErrorResponseCustomizer`.

For example, suppose you want to add a timestamp to all error responses.
You can do so by declaring the following bean:

```java
    @Bean
    public ApiErrorResponseCustomizer timestampErrorResponseCustomizer() {
        return new ApiErrorResponseCustomizer() {
            @Override
            public void customize(ApiErrorResponse response) {
                response.addErrorProperty("instant", Instant.now());
            }
        };
    }
```

An example resulting response could look like this:

```json
{
  "code": "USER_NOT_FOUND",
  "message": "Could not find user with id UserId{id=8c7fb13c-0924-47d4-821a-36f73558c898}",
  "instant": "2023-06-14T06:20:12.719357Z"
}
```

You can declare multiple such beans in your application.
If one of them throws an exception, that exception is logged and the response is returned without the changes of that bean.
