package io.github.wimdeblauwe.errorhandlingspringbootstarter.reactive;

import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.system.CapturedOutput;
import org.junit.jupiter.api.extension.ExtendWith;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiErrorResponse;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiErrorResponseCustomizer;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiExceptionHandler;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorContext;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ExceptionReporter;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.http.codec.autoconfigure.CodecsAutoConfiguration;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.ReactiveWebApplicationContextRunner;
import org.springframework.boot.webflux.autoconfigure.WebFluxAutoConfiguration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.server.MethodNotAllowedException;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Uses only the auto-configuration, like an application does. Tests that scan the package of the library also
 * find classes that the auto-configuration forgets to register.
 */
@ExtendWith(OutputCaptureExtension.class)
class ReactiveErrorHandlingConfigurationTest {

    private final ReactiveWebApplicationContextRunner contextRunner = new ReactiveWebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class,
                                                     CodecsAutoConfiguration.class,
                                                     WebFluxAutoConfiguration.class,
                                                     ReactiveErrorHandlingConfiguration.class));

    @Test
    void handlerReceivesTheRequest() {
        List<ErrorContext> contexts = new ArrayList<>();
        ApiExceptionHandler handler = new ApiExceptionHandler() {
            @Override
            public boolean canHandle(ErrorContext context) {
                contexts.add(context);
                return false;
            }

            @Override
            public ApiErrorResponse handle(ErrorContext context) {
                throw new UnsupportedOperationException();
            }
        };
        RuntimeException exception = new RuntimeException("Error in controller");
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.put("/users/42?name=x")
                                                                                         .acceptLanguageAsLocales(Locale.FRENCH));
        contextRunner.withBean("recorder", ApiExceptionHandler.class, () -> handler)
                     .run(context -> context.getBean(GlobalErrorWebExceptionHandler.class).handle(exchange, exception).block());

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(contexts).singleElement().satisfies(context -> {
            assertThat(context.exception()).isSameAs(exception);
            assertThat(context.method()).isEqualTo(HttpMethod.PUT);
            assertThat(context.path()).isEqualTo("/users/42");
            assertThat(context.locale()).isEqualTo(Locale.FRENCH);
        });
    }

    @Test
    void headersOfTheExceptionAreKept() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.post("/users/42"));
        contextRunner.withBean(ApiErrorResponseCustomizer.class, () -> (response, context) -> response.header("X-Test", "a", "b"))
                     .run(context -> context.getBean(GlobalErrorWebExceptionHandler.class)
                                            .handle(exchange, new MethodNotAllowedException(HttpMethod.POST, List.of(HttpMethod.GET)))
                                            .block());

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(exchange.getResponse().getHeaders().get("Allow")).containsExactly("GET");
        assertThat(exchange.getResponse().getHeaders().get("X-Test")).containsExactly("a", "b");
        assertThat(exchange.getResponse().getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_JSON);
    }

    @Test
    void reporterIsCalled() {
        List<ErrorContext> contexts = new ArrayList<>();
        RuntimeException exception = new RuntimeException("Error in controller");
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/users/42"));
        contextRunner.withBean("failingReporter", ExceptionReporter.class, () -> (context, response) -> {
                         throw new IllegalStateException("Error in reporter");
                     })
                     .withBean("recorder", ExceptionReporter.class, () -> (context, response) -> contexts.add(context))
                     .run(context -> context.getBean(GlobalErrorWebExceptionHandler.class).handle(exchange, exception).block());

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(contexts).singleElement().satisfies(context -> {
            assertThat(context.exception()).isSameAs(exception);
            assertThat(context.path()).isEqualTo("/users/42");
        });
    }

    @Test
    void serverErrorIsLoggedOnce(CapturedOutput output) {
        RuntimeException exception = new RuntimeException("Error in controller");
        contextRunner.run(context -> context.getBean(GlobalErrorWebExceptionHandler.class)
                                            .handle(MockServerWebExchange.from(MockServerHttpRequest.get("/users/42")), exception)
                                            .block());

        assertThat(output).containsOnlyOnce("java.lang.RuntimeException: Error in controller")
                          .contains("GET /users/42 failed with 500 RUNTIME (RuntimeException)");
    }

    @Test
    void loggingPropertiesAlsoApplyToServerErrors(CapturedOutput output) {
        contextRunner.withPropertyValues("error.handling.logging.detail=none")
                     .run(context -> context.getBean(GlobalErrorWebExceptionHandler.class)
                                            .handle(MockServerWebExchange.from(MockServerHttpRequest.get("/users/42")), new RuntimeException("Not logged"))
                                            .block());

        assertThat(output).doesNotContain("Not logged");
    }
}
