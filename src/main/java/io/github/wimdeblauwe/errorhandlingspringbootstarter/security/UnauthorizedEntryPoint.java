package io.github.wimdeblauwe.errorhandlingspringbootstarter.security;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet.ServletErrorHandler;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

import java.io.IOException;

/**
 * Use this {@link AuthenticationEntryPoint} implementation if you want to have a consistent response
 * with how this library works when the user is not authorized.
 * <p>
 * The library configures this automatically if {@code error.handling.servlet.handle-security-exceptions} is
 * {@code true}. Without that property, you need to add this to your security configuration. For example:
 *
 * <pre>
 *     public class WebSecurityConfiguration {
 *         &#64;Bean
 *         public UnauthorizedEntryPoint unauthorizedEntryPoint(ServletErrorHandler servletErrorHandler) {
 *             return new UnauthorizedEntryPoint(servletErrorHandler);
 *         }
 *
 *         &#64;Bean
 *         public SecurityFilterChain securityFilterChain(HttpSecurity http,
 *                                                        UnauthorizedEntryPoint unauthorizedEntryPoint) {
 *             http.authorizeHttpRequests(customizer -&gt; customizer.anyRequest().authenticated());
 *
 *             http.exceptionHandling(customizer -&gt; customizer.authenticationEntryPoint(unauthorizedEntryPoint));
 *
 *             return http.build();
 *         }
 *     }
 * </pre>
 *
 * @see ApiErrorResponseAccessDeniedHandler
 */
public class UnauthorizedEntryPoint implements AuthenticationEntryPoint {

    private final ServletErrorHandler errorHandler;

    public UnauthorizedEntryPoint(ServletErrorHandler errorHandler) {
        this.errorHandler = errorHandler;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException authException) throws IOException {
        errorHandler.handle(authException, request, response);
    }
}
