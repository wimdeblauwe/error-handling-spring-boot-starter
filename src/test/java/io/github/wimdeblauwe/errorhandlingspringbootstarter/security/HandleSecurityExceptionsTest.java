package io.github.wimdeblauwe.errorhandlingspringbootstarter.security;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet.ServletErrorHandler;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet.ServletErrorHandlingConfiguration;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Uses only the auto-configuration and the security configuration of an application.
 */
class HandleSecurityExceptionsTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class, ServletErrorHandlingConfiguration.class));
    private final WebApplicationContextRunner enabledContextRunner = contextRunner
            .withPropertyValues("error.handling.servlet.handle-security-exceptions=true");

    @Test
    void isDisabledByDefault() {
        contextRunner.withUserConfiguration(DefaultSecurity.class)
                     .run(context -> {
                         MockHttpServletResponse response = perform(context, new MockHttpServletRequest("GET", "/users"));

                         assertThat(response.getStatus()).isEqualTo(403);
                         assertThat(response.getContentAsString()).isEmpty();
                     });
    }

    @Test
    void handlesRequestWithoutAuthentication() {
        enabledContextRunner.withUserConfiguration(DefaultSecurity.class)
                            .run(context -> {
                                MockHttpServletResponse response = perform(context, new MockHttpServletRequest("GET", "/users"));

                                assertThat(response.getStatus()).isEqualTo(401);
                                assertThat(response.getContentAsString()).contains("\"code\":\"UNAUTHORIZED\"");
                            });
    }

    @Test
    void handlesDeniedRequest() {
        enabledContextRunner.withUserConfiguration(DefaultSecurity.class)
                            .run(context -> {
                                // Has no CSRF token
                                MockHttpServletResponse response = perform(context, new MockHttpServletRequest("POST", "/users"));

                                assertThat(response.getStatus()).isEqualTo(403);
                                assertThat(response.getContentAsString()).contains("\"code\":\"MISSING_CSRF_TOKEN\"");
                            });
    }

    @Test
    void applicationCanReplaceTheEntryPoint() {
        enabledContextRunner.withUserConfiguration(SecurityWithOwnEntryPoint.class)
                            .run(context -> {
                                assertThat(perform(context, new MockHttpServletRequest("GET", "/users")).getStatus()).isEqualTo(418);
                                assertThat(perform(context, new MockHttpServletRequest("POST", "/users")).getContentAsString()).contains("MISSING_CSRF_TOKEN");
                            });
    }

    @Test
    void httpBasicNeedsItsOwnEntryPointForAWrongPassword() {
        enabledContextRunner.withUserConfiguration(DefaultHttpBasic.class)
                            .run(context -> {
                                MockHttpServletResponse response = perform(context, requestWithWrongPassword());

                                assertThat(response.getStatus()).isEqualTo(401);
                                assertThat(response.getContentAsString()).isEmpty();
                            });
        enabledContextRunner.withUserConfiguration(HttpBasicWithEntryPoint.class)
                            .run(context -> assertThat(perform(context, requestWithWrongPassword()).getContentAsString())
                                    .contains("\"code\":\"BAD_CREDENTIALS\""));
    }

    private static MockHttpServletRequest requestWithWrongPassword() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/users");
        request.addHeader(HttpHeaders.AUTHORIZATION, "Basic " + HttpHeaders.encodeBasicAuth("user", "wrong", null));
        return request;
    }

    @Test
    void doesNothingWithoutSpringSecurity() {
        enabledContextRunner.withClassLoader(new FilteredClassLoader("org.springframework.security"))
                            .run(context -> assertThat(context).hasNotFailed()
                                                               .doesNotHaveBean(ServletSecurityErrorHandlingConfiguration.class));
    }

    private static MockHttpServletResponse perform(ApplicationContext context, MockHttpServletRequest request) throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        context.getBean("springSecurityFilterChain", Filter.class).doFilter(request, response, new MockFilterChain());
        return response;
    }

    @Configuration
    @EnableWebSecurity
    static class DefaultSecurity {
        @Bean
        SecurityFilterChain securityFilterChain(HttpSecurity http) {
            return http.authorizeHttpRequests(customizer -> customizer.anyRequest().authenticated()).build();
        }
    }

    @Configuration
    @EnableWebSecurity
    static class SecurityWithOwnEntryPoint {
        @Bean
        SecurityFilterChain securityFilterChain(HttpSecurity http) {
            return http.authorizeHttpRequests(customizer -> customizer.anyRequest().authenticated())
                       .exceptionHandling(customizer -> customizer.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.I_AM_A_TEAPOT)))
                       .build();
        }
    }

    @Configuration
    @EnableWebSecurity
    static class DefaultHttpBasic {
        @Bean
        SecurityFilterChain securityFilterChain(HttpSecurity http) {
            return http.authorizeHttpRequests(customizer -> customizer.anyRequest().authenticated())
                       .httpBasic(Customizer.withDefaults())
                       .build();
        }

        @Bean
        UserDetailsService userDetailsService() {
            return new InMemoryUserDetailsManager();
        }
    }

    @Configuration
    @EnableWebSecurity
    static class HttpBasicWithEntryPoint {
        @Bean
        SecurityFilterChain securityFilterChain(HttpSecurity http, ServletErrorHandler servletErrorHandler) {
            return http.authorizeHttpRequests(customizer -> customizer.anyRequest().authenticated())
                       .httpBasic(customizer -> customizer.authenticationEntryPoint(new UnauthorizedEntryPoint(servletErrorHandler)))
                       .build();
        }

        @Bean
        UserDetailsService userDetailsService() {
            return new InMemoryUserDetailsManager();
        }
    }
}
