package io.github.wimdeblauwe.errorhandlingspringbootstarter.security;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiErrorResponseCustomizer;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet.ServletErrorHandler;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet.ServletErrorHandlingConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.web.csrf.MissingCsrfTokenException;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Uses only the auto-configuration, like an application does.
 */
@ExtendWith(OutputCaptureExtension.class)
class SecurityErrorsTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class, ServletErrorHandlingConfiguration.class))
            .withBean(ApiErrorResponseCustomizer.class, () -> (response, context) -> response.property("path", context.path()));
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/users/42");
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @Test
    void entryPointFollowsTheSamePathAsControllers(CapturedOutput output) {
        contextRunner.run(context -> {
            new UnauthorizedEntryPoint(context.getBean(ServletErrorHandler.class))
                    .commence(request, response, new BadCredentialsException("Wrong password"));

            assertThat(response.getStatus()).isEqualTo(401);
            assertThat(response.getContentAsString()).isEqualTo("{\"code\":\"BAD_CREDENTIALS\",\"message\":\"Wrong password\",\"path\":\"/users/42\"}");
            assertThat(output).contains("Wrong password");
        });
    }

    @Test
    void accessDeniedHandlerFollowsTheSamePathAsControllers(CapturedOutput output) {
        contextRunner.withPropertyValues("error.handling.response.format=problem-detail")
                     .run(context -> {
                         new ApiErrorResponseAccessDeniedHandler(context.getBean(ServletErrorHandler.class))
                                 .handle(request, response, new MissingCsrfTokenException("abc"));

                         assertThat(response.getStatus()).isEqualTo(403);
                         assertThat(response.getContentType()).isEqualTo("application/problem+json;charset=UTF-8");
                         assertThat(response.getContentAsString()).contains("\"type\":\"missing-csrf-token\"", "\"path\":\"/users/42\"");
                         assertThat(output).contains("CSRF token");
                     });
    }
}
