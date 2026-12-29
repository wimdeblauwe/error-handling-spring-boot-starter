package io.github.wimdeblauwe.errorhandlingspringbootstarter.security;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet.ServletErrorHandler;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;

/**
 * Use this {@link AccessDeniedHandler} implementation if you want to have a consistent response
 * with how this library works when the user is not allowed to access a resource.
 * <p>
 * The library configures this automatically if {@code error.handling.servlet.handle-security-exceptions} is
 * {@code true}. Without that property, you need to add this to your security configuration. For example:
 *
 * <pre>
 *     public class WebSecurityConfiguration {
 *         &#64;Bean
 *         public AccessDeniedHandler accessDeniedHandler(ServletErrorHandler servletErrorHandler) {
 *             return new ApiErrorResponseAccessDeniedHandler(servletErrorHandler);
 *         }
 *
 *         &#64;Bean
 *         public SecurityFilterChain securityFilterChain(HttpSecurity http,
 *                                                        AccessDeniedHandler accessDeniedHandler) {
 *             http.authorizeHttpRequests(customizer -&gt; customizer.anyRequest().authenticated());
 *
 *             http.exceptionHandling(customizer -&gt; customizer.accessDeniedHandler(accessDeniedHandler));
 *
 *             return http.build();
 *         }
 *     }
 * </pre>
 *
 * @see UnauthorizedEntryPoint
 */
public class ApiErrorResponseAccessDeniedHandler implements AccessDeniedHandler {

    private final ServletErrorHandler errorHandler;

    public ApiErrorResponseAccessDeniedHandler(ServletErrorHandler errorHandler) {
        this.errorHandler = errorHandler;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException accessDeniedException)
            throws IOException {
        errorHandler.handle(accessDeniedException, request, response);
    }
}
