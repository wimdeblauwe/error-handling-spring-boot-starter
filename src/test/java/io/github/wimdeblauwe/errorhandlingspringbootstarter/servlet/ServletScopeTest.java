package io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingFacade;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.http.converter.autoconfigure.HttpMessageConvertersAutoConfiguration;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.boot.webmvc.autoconfigure.WebMvcAutoConfiguration;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Uses only the auto-configuration, like an application does.
 */
class ServletScopeTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class,
                                                     HttpMessageConvertersAutoConfiguration.class,
                                                     WebMvcAutoConfiguration.class,
                                                     ServletErrorHandlingConfiguration.class))
            .withBean(UserRestController.class)
            .withBean(PageController.class);

    @Test
    void onlyRestControllersByDefault() {
        run(contextRunner, mvc -> {
            assertCode(mvc.get().uri("/users"), 500, "ILLEGAL_STATE");
            assertThat(mvc.get().uri("/unknown")).hasStatus(404).body().isEmpty();
            assertThat(mvc.delete().uri("/users")).hasStatus(405).body().isEmpty();
            assertThat(mvc.get().uri("/page")).hasFailed();
        });
    }

    @Test
    void allErrors() {
        run(contextRunner.withPropertyValues("error.handling.servlet.scope=all"), this::assertAllErrorsAreHandled);
        run(contextRunner.withPropertyValues("error.handling.servlet.scope=ALL"), this::assertAllErrorsAreHandled);
    }

    @Test
    void adviceOfTheApplicationIsUsed() {
        run(contextRunner.withBean(FallbackExceptionHandler.class), this::assertAllErrorsAreHandled);
        contextRunner.withBean(FallbackExceptionHandler.class)
                     .withPropertyValues("error.handling.servlet.scope=all")
                     .run(context -> assertThat(context).getBean(ErrorHandlingControllerAdvice.class).isInstanceOf(FallbackExceptionHandler.class));
    }

    private void assertAllErrorsAreHandled(MockMvcTester mvc) {
        assertCode(mvc.get().uri("/users"), 500, "ILLEGAL_STATE");
        assertCode(mvc.get().uri("/unknown"), 404, "NO_RESOURCE_FOUND");
        assertCode(mvc.delete().uri("/users"), 405, "HTTP_REQUEST_METHOD_NOT_SUPPORTED");
        assertThat(mvc.delete().uri("/users")).headers().hasHeaderSatisfying("Allow", values -> assertThat(String.join(",", values)).contains("GET", "POST"));
        assertCode(mvc.post().uri("/users").contentType(MediaType.TEXT_PLAIN).content("x"), 415, "HTTP_MEDIA_TYPE_NOT_SUPPORTED");
        assertCode(mvc.get().uri("/users/export").accept(MediaType.APPLICATION_JSON), 406, "HTTP_MEDIA_TYPE_NOT_ACCEPTABLE");
        assertCode(mvc.get().uri("/page"), 500, "ILLEGAL_STATE");
    }

    private static void assertCode(MockMvcTester.MockMvcRequestBuilder request, int status, String code) {
        assertThat(request).hasStatus(status).bodyJson().extractingPath("$.code").isEqualTo(code);
    }

    private static void run(WebApplicationContextRunner contextRunner, Consumer<MockMvcTester> test) {
        contextRunner.run(context -> {
            MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
            test.accept(MockMvcTester.create(mockMvc));
        });
    }

    @RestController
    static class UserRestController {
        @GetMapping("/users")
        String find() {
            throw new IllegalStateException("Error in REST controller");
        }

        @PostMapping(path = "/users", consumes = MediaType.APPLICATION_JSON_VALUE)
        void create() {
            // Only the content type matters
        }

        @GetMapping(path = "/users/export", produces = MediaType.TEXT_PLAIN_VALUE)
        String export() {
            return "";
        }
    }

    @Controller
    static class PageController {
        @GetMapping("/page")
        String page() {
            throw new IllegalStateException("Error in page");
        }
    }

    @ControllerAdvice
    static class FallbackExceptionHandler extends ErrorHandlingControllerAdvice {
        FallbackExceptionHandler(ErrorHandlingFacade errorHandlingFacade, ServletResponseFactory responseFactory) {
            super(errorHandlingFacade, responseFactory);
        }
    }
}
