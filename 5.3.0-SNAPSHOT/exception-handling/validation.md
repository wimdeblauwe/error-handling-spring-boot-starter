# Validation

> The response for validation errors on request bodies, parameters and Spring components.

Source: https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.3.0-SNAPSHOT/exception-handling/validation/

There are 4 cases where this library will create specific JSON responses when validation errors occur.
[The response](#the-response) is similar for all of them.

## Request body

When using `@Valid` in the parameter of a controller method for a request body.
For example:

```java
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/example")
public class MyExampleController {

    @PostMapping
    public MyResponse doSomething(@Valid @RequestBody ExampleRequestBody requestBody ) {
        // ...
    }
}
```

## Request parameter

When annotating an `@RequestParam` parameter with extra validation annotations.
For example:

```java
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.constraints.NotBlank;

@RestController
@RequestMapping("/example")
@Validated
public class MyExampleController {

    @GetMapping
    public MyResponse doSomething(@NotBlank @RequestParam("param") String param ) {
        // ...
    }
}
```

> **Note**
>
> You need to add the `org.springframework.validation.annotation.Validated` annotation on the _controller_ class, otherwise the validation annotations on the request parameter will not work.

## Class mapped to request parameters

When using `@Valid` in the parameter of a controller method for a class that is mapped to request parameters.
For example:

```java
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/example")
public class MyExampleController {

    @GetMapping
    public MyResponse doSomething(@Valid ExampleRequestParameters requestParameters ) {
        // ...
    }
}
```

Where `ExampleRequestParameters` would have standard or custom validation annotations.

## Spring component

When using validation annotations on Spring components that are themselves annotated with [`@Validated`](https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/validation/annotation/Validated.html).
For example:

```java
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@Service
@Validated
public class TestService {
    void doSomething(@Valid TestRequestBody requestBody,
                     @NotNull String extraArg) {

    }
}
```

## The response

In all cases, the response JSON will be similar to this:

```json
{
  "code": "VALIDATION_FAILED",
  "message": "Validation failed for object='exampleRequestBody'. Error count: 4",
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
  ],
  "globalErrors": [
    {
      "code": "ValidCustomer",
      "message": "Invalid customer"
    },
    {
      "code": "ValidCustomer",
      "message": "UserAlreadyExists"
    }
  ],
  "parameterErrors": [
    {
      "code": "REQUIRED_NOT_NULL",
      "message": "must not be null",
      "parameter": "extraArg",
      "rejectedValue": null
    }
  ]
}
```

- The `code` is always `VALIDATION_FAILED` (unless there was an [override](https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.3.0-SNAPSHOT/configuration/error-codes.md) defined).
- The `message` indicates what object failed the validation and also indicates the amount of validation errors.
- The `fieldErrors` array contains all field-level validation problems.
  It shows the name of the property that failed the validation and the value that was received in the request.
- The `parameterErrors` array contains all the parameter-level validation problems.
  It shows the name of the parameter that failed the validation and the value that was received in the request.
- The `globalErrors` array contains the class-level validation problems.

## Global errors

The `code` and `message` used for `globalErrors` is based on the annotation that was used for validation:

```java
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = CustomerValidator.class)
public @interface ValidCustomer {
    String message() default "Invalid customer";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
```

As well as the template that is used in the validator itself:

```java
public class CustomerValidator implements ConstraintValidator<ValidCustomer, CreateCustomerFormData> {
    @Override
    public boolean isValid(CreateCustomerFormData formData, ConstraintValidatorContext context) {

        if(...) {
            context.buildConstraintViolationWithTemplate("UserAlreadyExists").addConstraintViolation();
        }
    }
}
```

If you want to change the message for the global errors, the default Spring mechanism to do so keeps working.

So use `{}` to indicate that Spring should search the `messages.properties` file:

```java
context.buildConstraintViolationWithTemplate("{UserAlreadyExists}").addConstraintViolation();
```

Now add the translation to the `messages.properties`:

```properties
UserAlreadyExists=The user already exists
```

This results in:

```json
{
  "code": "VALIDATION_FAILED",
  "message": "Validation failed for object='exampleRequestBody'. Error count: 2",
  "globalErrors": [
    {
      "code": "INVALID_CUSTOMER",
      "message": "Invalid customer"
    },
    {
      "code": "INVALID_CUSTOMER",
      "message": "The user already exists"
    }
  ]
}
```
