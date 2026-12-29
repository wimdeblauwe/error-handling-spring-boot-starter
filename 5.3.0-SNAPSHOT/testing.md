# Testing

> Use the library in tests with @SpringBootTest, @WebMvcTest and @WebFluxTest.

Source: https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.3.0-SNAPSHOT/testing/

## `@SpringBootTest`

There is nothing special to configure for unit tests that use `@SpringBootTest`.
The library is automatically active when it is on the classpath.

## `@WebMvcTest`

There is nothing special to configure for unit tests that use `@WebMvcTest`.
The library is automatically active when it is on the classpath.

If you have [custom exception handlers](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.3.0-SNAPSHOT/exception-handling/custom-handlers.md), you will need to add them using `@Import` to have them loaded in your `@WebMvcTest`:

```java
@WebMvcTest(MyController.class)
@Import(MyCustomExceptionHandler.class)
class MyControllerTests {

}
```

## `@WebFluxTest`

There is nothing special to configure for unit tests that use `@WebFluxTest`.
The library is automatically active when it is on the classpath.

If you have [custom exception handlers](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.3.0-SNAPSHOT/exception-handling/custom-handlers.md), you will need to add them using `@Import` to have them loaded in your `@WebFluxTest`:

```java
@WebFluxTest(MyController.class)
@Import(MyCustomExceptionHandler.class)
class MyControllerTests {

}
```
