package io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiErrorResponse;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingFacade;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.web.bind.annotation.ResponseStatus;

import static io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorContexts.contextOf;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The migration guide has these properties for users who want the defaults of 5.x back.
 */
@ExtendWith(OutputCaptureExtension.class)
class OldDefaultsTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class, ServletErrorHandlingConfiguration.class))
            .withPropertyValues("error.handling.match-superclasses=false",
                                "error.handling.logging.detail=message",
                                "error.handling.logging.level=error",
                                "error.handling.response.include-message=always");

    @Test
    void responseHasTheOriginalMessage() {
        assertThat(handle(contextRunner, new IllegalStateException("No connection")).getMessage()).isEqualTo("No connection");
        assertThat(handle(contextRunner, new HttpMessageNotReadableException("JSON parse error", new MockHttpInputMessage(new byte[0]))).getMessage())
                .isEqualTo("JSON parse error");
    }

    @Test
    void superclassesAreNotMatched() {
        assertThat(handle(contextRunner.withPropertyValues("error.handling.http-statuses[java.lang.RuntimeException]=BAD_REQUEST"),
                          new IllegalStateException()).getHttpStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(handle(contextRunner, new SpecialNotFoundException()).getHttpStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @Test
    void everythingIsOneLineOnError(CapturedOutput output) {
        handle(contextRunner, new IllegalStateException("Server error"));
        handle(contextRunner, new NotFoundException());

        assertThat(output).contains("500 ILLEGAL_STATE: Server error", "404 NOT_FOUND", "ERROR")
                          .doesNotContain("WARN", "at io.github.wimdeblauwe");
    }

    private static ApiErrorResponse handle(WebApplicationContextRunner contextRunner, Exception exception) {
        ApiErrorResponse[] response = new ApiErrorResponse[1];
        contextRunner.run(context -> response[0] = context.getBean(ErrorHandlingFacade.class).handle(contextOf(exception)));
        return response[0];
    }

    @ResponseStatus(HttpStatus.NOT_FOUND)
    static class NotFoundException extends RuntimeException {
    }

    static class SpecialNotFoundException extends NotFoundException {
    }
}
