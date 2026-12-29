# Spring Security

> Handle Spring Security exceptions, and return the same responses for unauthorized and denied requests.

Source: https://wimdeblauwe.github.io/error-handling-spring-boot-starter/5.3.0-SNAPSHOT/exception-handling/spring-security/

## Handled exceptions

If Spring Security is on the classpath, then those exceptions will be handled.
They will just have a `code` and a `message`.

For example:

```json
{
  "code": "ACCESS_DENIED",
  "message": "Access is denied"
}
```

The full list of Exception types that are handled:

- `AccessDeniedException`
- `AuthorizationDeniedException`
- `AccountExpiredException`
- `AuthenticationCredentialsNotFoundException`
- `AuthenticationServiceException`
- `BadCredentialsException`
- `UsernameNotFoundException`
- `InsufficientAuthenticationException`
- `LockedException`
- `DisabledException`

## AuthenticationEntryPoint

By default, the library will not provide a response when there is an unauthorized exception.
It is impossible for this library to provide auto-configuration for this.

There is however a class `io.github.wimdeblauwe.errorhandlingspringbootstarter.UnauthorizedEntryPoint` that you can configure in your own security configuration to get the expected behaviour.

First, define the class as a Spring bean.
Second, set the bean as the entrypoint.

Example configuration:

```java
import tools.jackson.databind.ObjectMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.UnauthorizedEntryPoint;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorCodeMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorMessageMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.HttpStatusMapper;

import org.springframework.context.annotation.Bean;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

public class WebSecurityConfiguration {
    @Bean
    public UnauthorizedEntryPoint unauthorizedEntryPoint(HttpStatusMapper httpStatusMapper,
                                                         ErrorCodeMapper errorCodeMapper,
                                                         ErrorMessageMapper errorMessageMapper,
                                                         ObjectMapper objectMapper) {
        return new UnauthorizedEntryPoint(httpStatusMapper, errorCodeMapper, errorMessageMapper, objectMapper);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   UnauthorizedEntryPoint unauthorizedEntryPoint) throws Exception {
        http.httpBasic(AbstractHttpConfigurer::disable);

        http.authorizeHttpRequests(customizer -> customizer.anyRequest().authenticated());

        http.exceptionHandling(customizer -> customizer.authenticationEntryPoint(unauthorizedEntryPoint));

        return http.build();
    }
}
```

The highlighted lines define the `UnauthorizedEntryPoint` as a bean and use it in the security configuration.

## AccessDeniedHandler

Similar to the [AuthenticationEntryPoint](#authenticationentrypoint), there is also an `AccessDeniedHandler` implementation available at `io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiErrorResponseAccessDeniedHandler`.

Example configuration:

```java
import tools.jackson.databind.ObjectMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiErrorResponseAccessDeniedHandler;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorCodeMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorMessageMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.HttpStatusMapper;

import org.springframework.context.annotation.Bean;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

public class WebSecurityConfiguration {

    @Bean
    public AccessDeniedHandler accessDeniedHandler(HttpStatusMapper httpStatusMapper,
                                                   ErrorCodeMapper errorCodeMapper,
                                                   ErrorMessageMapper errorMessageMapper,
                                                   ObjectMapper objectMapper) {
        return new ApiErrorResponseAccessDeniedHandler(objectMapper, httpStatusMapper, errorCodeMapper, errorMessageMapper);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   AccessDeniedHandler accessDeniedHandler) throws Exception {
        http.httpBasic(AbstractHttpConfigurer::disable);

        http.authorizeHttpRequests(customizer -> customizer.anyRequest().authenticated());

        http.exceptionHandling(customizer -> customizer.accessDeniedHandler(accessDeniedHandler));

        return http.build();
    }
}
```

The highlighted lines define the `AccessDeniedHandler` as a bean and use it in the security configuration.

> **Note**
>
> You can perfectly combine the `AccessDeniedHandler` with the `UnauthorizedEntryPoint`:
>
> ```java
>     @Bean
>     public SecurityFilterChain securityFilterChain(HttpSecurity http,
>                                                    UnauthorizedEntryPoint unauthorizedEntryPoint,
>                                                    AccessDeniedHandler accessDeniedHandler) throws Exception {
>         http.httpBasic(AbstractHttpConfigurer::disable);
>
>         http.authorizeHttpRequests(customizer -> customizer.anyRequest().authenticated());
>
>         http.exceptionHandling(customizer -> customizer
>                 .authenticationEntryPoint(unauthorizedEntryPoint)
>                 .accessDeniedHandler(accessDeniedHandler));
>
>         return http.build();
>     }
> ```
