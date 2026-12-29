# Super class hierarchy search

> Configure a group of exceptions at once through their common superclass.

Source: https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.4.0-SNAPSHOT/configuration/super-class-hierarchy/

By default, the library will only match [HTTP response status](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.4.0-SNAPSHOT/configuration/http-status.md), [error codes](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.4.0-SNAPSHOT/configuration/error-codes.md) or [error messages](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.4.0-SNAPSHOT/configuration/error-messages.md) settings in the properties when there is an exact match with the full qualified name of the `Exception`.

If you want to define settings for a group of Exceptions that share a common superclass, then this is possible by enabling the `error.handling.search-super-class-hierarchy` setting:

```properties
error.handling.search-super-class-hierarchy=true
```

With this in place, we can for instance set the properties for any `RuntimeException` sub-class like this:

```properties
error.handling.http-statuses.java.lang.RuntimeException=bad_request
error.handling.codes.java.lang.RuntimeException=RUNTIME_EXCEPTION
error.handling.messages.java.lang.RuntimeException=A runtime exception has happened
```

Assume this exception is thrown:

```java
public class MyException extends RuntimeException {}
```

Then the response will be:

```json
{
  "code": "RUNTIME_EXCEPTION",
  "message": "A runtime exception has happened"
}
```

## Reset to the default message

Consider the case where you have an exception like:

```java
public class ApplicationException extends RuntimeException {}
```

but you already have the following configuration:

```properties
error.handling.messages.java.lang.RuntimeException=A runtime exception has happened
error.handling.search-super-class-hierarchy=true
```

You may reset back to default error messaging from a certain point in the class hierarchy (say
`my.ApplicationException`) by providing an empty value for that exception.

```properties
error.handling.messages.my.ApplicationException=
```

Now, `ApplicationException` and its subclasses will fall back to default messaging behaviour, rather than always showing "A runtime exception has happened".
