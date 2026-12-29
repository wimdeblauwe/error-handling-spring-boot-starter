package io.github.wimdeblauwe.errorhandlingspringbootstarter.security;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet.ServletErrorHandler;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.AuthenticationEntryPoint;

/**
 * Lets Spring Security use the responses of this library for the requests that it rejects.
 */
@Configuration
@ConditionalOnClass({HttpSecurity.class, AuthenticationEntryPoint.class})
@ConditionalOnProperty("error.handling.servlet.handle-security-exceptions")
public class ServletSecurityErrorHandlingConfiguration {

    /**
     * Spring Security applies this to every {@link HttpSecurity}, before the application gets it to define a filter
     * chain. It runs before the customizers of the application, so the application can still replace both.
     */
    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public Customizer<HttpSecurity> errorHandlingHttpSecurityCustomizer(ServletErrorHandler servletErrorHandler) {
        return http -> http.exceptionHandling(customizer -> customizer
                .authenticationEntryPoint(new UnauthorizedEntryPoint(servletErrorHandler))
                .accessDeniedHandler(new ApiErrorResponseAccessDeniedHandler(servletErrorHandler)));
    }
}
