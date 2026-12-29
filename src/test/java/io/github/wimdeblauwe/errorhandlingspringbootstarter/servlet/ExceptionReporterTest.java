package io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.*;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.security.ApiErrorResponseAccessDeniedHandler;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.security.UnauthorizedEntryPoint;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.context.request.ServletWebRequest;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorContexts.contextOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

/**
 * Uses only the auto-configuration, like an application does.
 */
@ExtendWith(OutputCaptureExtension.class)
class ExceptionReporterTest {

    private final List<String> reports = new ArrayList<>();
    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class, ServletErrorHandlingConfiguration.class))
            .withBean("recorder", ExceptionReporter.class, () -> (context, response) -> reports.add(
                    "%s %s: %s %s".formatted(context.method(), context.path(), response.getHttpStatus().value(), context.exception().getMessage())));
    private final MockHttpServletRequest request = new MockHttpServletRequest("PUT", "/users/42");
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @Test
    void reportsControllerExceptions() {
        contextRunner.run(context -> context.getBean(ErrorHandlingControllerAdvice.class)
                                            .handleException(new RuntimeException("Error in controller"), new ServletWebRequest(request), Locale.ENGLISH));

        assertThat(reports).containsExactly("PUT /users/42: 500 Error in controller");
    }

    @Test
    void reportsFilterExceptions() {
        contextRunner.withPropertyValues("error.handling.servlet.handle-filter-exceptions=true")
                     .run(context -> context.getBean(FilterChainExceptionHandlerFilter.class)
                                            .doFilter(request, response, (req, res) -> {
                                                throw new IllegalStateException("Error in filter");
                                            }));

        assertThat(reports).containsExactly("PUT /users/42: 500 Error in filter");
    }

    @Test
    void reportsSecurityExceptions() {
        contextRunner.run(context -> {
            ServletErrorHandler errorHandler = context.getBean(ServletErrorHandler.class);
            new UnauthorizedEntryPoint(errorHandler).commence(request, response, new BadCredentialsException("Wrong password"));
            new ApiErrorResponseAccessDeniedHandler(errorHandler).handle(request, response, new AccessDeniedException("Not allowed"));
        });

        assertThat(reports).containsExactly("PUT /users/42: 401 Wrong password", "PUT /users/42: 403 Not allowed");
    }

    @Test
    void reporterGetsTheResponseOfTheClient() {
        List<ApiErrorResponse> responses = new ArrayList<>();
        contextRunner.withBean(ApiErrorResponseCustomizer.class, () -> (response, context) -> response.property("extra", "value"))
                     .withBean("responses", ExceptionReporter.class, () -> (context, response) -> responses.add(response))
                     .run(context -> {
                         ApiErrorResponse response = context.getBean(ErrorHandlingFacade.class).handle(contextOf(new RuntimeException("Error")));

                         assertThat(responses).singleElement().isSameAs(response);
                         assertThat(response.getProperties()).containsExactly(entry("extra", "value"));
                     });
    }

    @Test
    void reportsExceptionsThatAreNotLogged(CapturedOutput output) {
        contextRunner.withPropertyValues("error.handling.exception-logging=NO_LOGGING")
                     .run(context -> context.getBean(ErrorHandlingFacade.class).handle(contextOf(new RuntimeException("Logging is off"))));
        contextRunner.withBean(LoggingServiceFilter.class, () -> (response, exception) -> false)
                     .run(context -> context.getBean(ErrorHandlingFacade.class).handle(contextOf(new RuntimeException("Filtered"))));

        assertThat(reports).containsExactly("GET /test: 500 Logging is off", "GET /test: 500 Filtered");
        assertThat(output).doesNotContain("Logging is off", "Filtered");
    }

    @Test
    void failingReportersHaveNoEffectOnTheResponse(CapturedOutput output) {
        contextRunner.withUserConfiguration(FailingReporters.class)
                     .run(context -> {
                         ApiErrorResponse response = context.getBean(ErrorHandlingFacade.class).handle(contextOf(new RuntimeException("Original error")));

                         assertThat(response.getMessage()).isEqualTo("Original error");
                         assertThat(reports).containsExactly("GET /test: 500 Original error");
                         assertThat(output).contains("Original error", "Error in reporter", "com/example/ErrorTracker");
                     });
    }

    @Test
    void reportersRunInOrder() {
        contextRunner.withBean("reports", List.class, () -> reports)
                     .withUserConfiguration(OrderedReporters.class)
                     .run(context -> context.getBean(ErrorHandlingFacade.class).handle(contextOf(new RuntimeException("Error"))));

        assertThat(reports).containsExactly("first", "second", "GET /test: 500 Error");
    }

    @Configuration
    static class FailingReporters {
        @Bean
        @Order(1)
        ExceptionReporter throwsException() {
            return (context, response) -> {
                throw new IllegalStateException("Error in reporter");
            };
        }

        @Bean
        @Order(2)
        ExceptionReporter throwsError() {
            return (context, response) -> {
                throw new NoClassDefFoundError("com/example/ErrorTracker");
            };
        }
    }

    @Configuration
    static class OrderedReporters {
        @Bean
        @Order(2)
        ExceptionReporter second(List<String> reports) {
            return (context, response) -> reports.add("second");
        }

        @Bean
        @Order(1)
        ExceptionReporter first(List<String> reports) {
            return (context, response) -> reports.add("first");
        }
    }
}
