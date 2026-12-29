package io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Uses only the auto-configuration, like an application does. Tests that scan the package of the library also
 * find classes that the auto-configuration forgets to register.
 */
class ServletErrorHandlingConfigurationTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class, ServletErrorHandlingConfiguration.class));

    @Test
    void apiErrorResponseCanBeDeserialized() {
        String json = """
                {
                  "code": "VALIDATION_FAILED",
                  "message": "Validation failed",
                  "fieldErrors": [{"code": "INVALID_SIZE", "property": "name", "message": "too short", "rejectedValue": "a", "path": "name"}]
                }
                """;
        contextRunner.run(context -> {
            ApiErrorResponse response = context.getBean(ObjectMapper.class).readValue(json, ApiErrorResponse.class);

            assertThat(response.getCode()).isEqualTo("VALIDATION_FAILED");
            assertThat(response.getFieldErrors()).singleElement()
                                                 .satisfies(error -> assertThat(error.getCode()).isEqualTo("INVALID_SIZE"));
        });
    }
}
