package io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiErrorResponseCustomizer;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingFacade;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Uses only the auto-configuration, like an application does.
 */
@ExtendWith(OutputCaptureExtension.class)
class ServletErrorHandlerTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class, ServletErrorHandlingConfiguration.class))
            // Without this, the message with the € is not in the response
            .withPropertyValues("error.handling.response.include-message=always");
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/users/42");
    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private final RuntimeException exception = new RuntimeException("Error: €");

    @Test
    void writesTheStandardFormat() {
        contextRunner.withBean(ApiErrorResponseCustomizer.class, () -> (response, context) -> response.property("path", context.path()))
                     .run(context -> {
                         assertThat(context.getBean(ServletErrorHandler.class).handle(exception, request, response)).isTrue();

                         assertThat(response.getStatus()).isEqualTo(500);
                         assertThat(response.getContentType()).isEqualTo("application/json;charset=UTF-8");
                         assertThat(response.getContentAsString()).isEqualTo("{\"code\":\"RUNTIME\",\"message\":\"Error: €\",\"path\":\"/users/42\"}");
                         assertThat(response.getContentLength()).isEqualTo(response.getContentAsByteArray().length);
                     });
    }

    @Test
    void writesTheProblemDetailFormat() {
        contextRunner.withPropertyValues("error.handling.response.format=problem-detail")
                     .run(context -> {
                         context.getBean(ServletErrorHandler.class).handle(exception, request, response);

                         assertThat(response.getContentType()).isEqualTo("application/problem+json;charset=UTF-8");
                         assertThat(response.getContentAsString()).contains("\"type\":\"runtime\"", "\"status\":500", "\"detail\":\"Error: €\"");
                     });
    }

    @Test
    void usesTheResponseFactoryOfTheApplication() {
        contextRunner.withBean(ServletResponseFactory.class, () -> errorResponse -> ResponseEntity.status(503)
                                                                                                  .header("Retry-After", "10")
                                                                                                  .header("X-Test", "a", "b")
                                                                                                  .body(Map.of("custom", errorResponse.getCode())))
                     .run(context -> {
                         context.getBean(ServletErrorHandler.class).handle(exception, request, response);

                         assertThat(response.getStatus()).isEqualTo(503);
                         assertThat(response.getHeader("Retry-After")).isEqualTo("10");
                         assertThat(response.getHeaders("X-Test")).containsExactly("a", "b");
                         assertThat(response.getContentType()).isEqualTo("application/json;charset=UTF-8");
                         assertThat(response.getContentAsString()).isEqualTo("{\"custom\":\"RUNTIME\"}");
                     });
    }

    @Test
    void headersOfTheExceptionAreKept() {
        contextRunner.run(context -> {
            context.getBean(ServletErrorHandler.class).handle(new HttpRequestMethodNotSupportedException("POST", List.of("GET", "PUT")), request, response);

            assertThat(response.getStatus()).isEqualTo(405);
            assertThat(response.getHeader("Allow")).isEqualTo("GET, PUT");
            assertThat(response.getContentType()).isEqualTo("application/json;charset=UTF-8");
        });
    }

    @Test
    void headersDoNotDependOnTheResponseFactory() {
        contextRunner.withBean(ServletResponseFactory.class, () -> errorResponse -> ResponseEntity.status(503).header("Retry-After", "10").body(Map.of()))
                     .withBean(ApiErrorResponseCustomizer.class, () -> (response, context) -> response.header("Retry-After", "20").header("X-Test", "a", "b"))
                     .run(context -> {
                         ResponseEntity<?> entity = context.getBean(ErrorHandlingControllerAdvice.class)
                                                           .handleException(exception, new ServletWebRequest(request), Locale.ENGLISH);
                         context.getBean(ServletErrorHandler.class).handle(exception, request, response);

                         assertThat(entity.getHeaders().get("Retry-After")).containsExactly("10");
                         assertThat(entity.getHeaders().get("X-Test")).containsExactly("a", "b");
                         assertThat(response.getHeaders("Retry-After")).containsExactly("10");
                         assertThat(response.getHeaders("X-Test")).containsExactly("a", "b");
                     });
    }

    @Test
    void replacesABodyThatWasNotSentYet() {
        contextRunner.run(context -> {
            response.setHeader("Access-Control-Allow-Origin", "https://example.com");
            response.setContentLength(1000);
            response.getOutputStream().write("half a response".getBytes(StandardCharsets.UTF_8));

            context.getBean(ServletErrorHandler.class).handle(exception, request, response);

            assertThat(response.getContentAsString()).isEqualTo("{\"code\":\"RUNTIME\",\"message\":\"Error: €\"}");
            assertThat(response.getContentLength()).isEqualTo(response.getContentAsByteArray().length);
            assertThat(response.getHeader("Access-Control-Allow-Origin")).isEqualTo("https://example.com");
        });
    }

    @Test
    void filterThrowsTheExceptionAgainWhenTheResponseWasAlreadySent(CapturedOutput output) {
        FilterChain filterChain = (req, res) -> {
            res.getWriter().write("half a response");
            res.flushBuffer();
            throw exception;
        };
        contextRunner.withPropertyValues("error.handling.servlet.handle-filter-exceptions=true")
                     .run(context -> {
                         FilterChainExceptionHandlerFilter filter = context.getBean(FilterChainExceptionHandlerFilter.class);

                         assertThatExceptionOfType(RuntimeException.class)
                                 .isThrownBy(() -> filter.doFilter(request, response, filterChain))
                                 .isSameAs(exception);

                         assertThat(response.getContentAsString()).isEqualTo("half a response");
                         assertThat(output).containsOnlyOnce("Error: €");
                     });
    }

    @Test
    void applicationWithoutObjectMapperStarts() {
        new WebApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(ServletErrorHandlingConfiguration.class))
                .run(context -> assertThat(context).hasNotFailed().hasSingleBean(ErrorHandlingFacade.class));
    }
}
