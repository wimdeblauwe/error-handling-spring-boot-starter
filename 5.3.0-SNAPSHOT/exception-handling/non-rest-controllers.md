# Exceptions outside REST controllers

> Handle exceptions that never reach a @RestController.

Source: https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.3.0-SNAPSHOT/exception-handling/non-rest-controllers/

The library is set up in such a way that only exceptions coming from `@RestController` classes are handled.
This avoids that the library would interfere with `@Controller` method exceptions, if you have a mixed setup with for instance an admin backend using `@Controller` for the web interface and an actual API for a mobile app using `@RestController`.

The consequence of this is that exceptions that never hit an `@RestController` are [not processed by the library](https://github.com/spring-projects/spring-framework/issues/29120).
Examples of such exceptions:

- `org.springframework.web.HttpRequestMethodNotSupportedException`
- `org.springframework.web.HttpMediaTypeNotSupportedException`

If you would like to have support for those exceptions (and your project is only using `@RestController` classes), then you can define this class:

```java
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingFacade;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet.ErrorHandlingControllerAdvice;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet.ServletResponseFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.web.bind.annotation.ControllerAdvice;

@ControllerAdvice
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class FallbackExceptionHandler extends ErrorHandlingControllerAdvice {

    public FallbackExceptionHandler(ErrorHandlingFacade errorHandlingFacade,
                                    ServletResponseFactory responseFactory) {
        super(errorHandlingFacade, responseFactory);
    }
}
```
