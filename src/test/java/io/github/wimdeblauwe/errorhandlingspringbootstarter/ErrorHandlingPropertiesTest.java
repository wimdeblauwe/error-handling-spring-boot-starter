package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingProperties.LogDetail;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.logging.LogLevel;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

@ExtendWith(SpringExtension.class)
@EnableConfigurationProperties(value = ErrorHandlingProperties.class)
@TestPropertySource("error-handling-properties-test.properties")
class ErrorHandlingPropertiesTest {

    @Autowired
    private ErrorHandlingProperties properties;

    @Test
    void loadProperties() {
        assertThat(properties).isNotNull();
        assertThat(properties.isEnabled()).isFalse();
        ErrorHandlingProperties.Response response = properties.getResponse();
        assertThat(response.getFormat()).isEqualTo(ErrorHandlingProperties.ResponseFormat.PROBLEM_DETAIL);
        assertThat(response.isIncludeStatus()).isTrue();
        assertThat(response.isIncludePath()).isFalse();
        assertThat(response.getProblemDetail().getTypePrefix()).isEqualTo("https://example.org/");
        assertThat(response.getProblemDetail().isKebabCaseType()).isFalse();
        assertThat(response.getFieldNames().getCode()).isEqualTo("kode");
        assertThat(response.getFieldNames().getMessage()).isEqualTo("description");
        assertThat(response.getFieldNames().getFieldErrors()).isEqualTo("veldFouten");
        assertThat(response.getFieldNames().getGlobalErrors()).isEqualTo("globaleFouten");
        assertThat(properties.getLogging().getDetail()).isEqualTo(LogDetail.STACKTRACE);
        assertThat(properties.getLogging().getDetailByHttpStatus()).containsExactly(entry("40x", LogDetail.NONE));
        assertThat(properties.getLogging().getDetailByException()).containsExactly(entry("java.lang.IllegalArgumentException", LogDetail.MESSAGE));
        assertThat(properties.getLogging().getLevel()).isEqualTo(LogLevel.INFO);
        assertThat(properties.getLogging().getLevelByHttpStatus()).containsExactly(entry("500", LogLevel.ERROR));
        assertThat(properties.getLogging().getLevelByException()).containsExactly(entry("java.lang.IllegalArgumentException", LogLevel.OFF));
        assertThat(properties.getDefaultCodeStrategy()).isEqualTo(ErrorHandlingProperties.DefaultCodeStrategy.FULLY_QUALIFIED_NAME);
        assertThat(properties.isMatchSuperclasses()).isTrue();
        assertThat(properties.getServlet().isHandleFilterExceptions()).isTrue();
        assertThat(properties.getHttpStatuses())
                .hasSize(1)
                .hasEntrySatisfying("java.lang.IllegalArgumentException", httpStatus -> assertThat(httpStatus).isEqualTo(HttpStatus.BAD_REQUEST));
        assertThat(properties.getCodes())
                .hasSize(1)
                .hasEntrySatisfying("java.lang.NullPointerException", code -> assertThat(code).isEqualTo("NPE"));
        assertThat(properties.getMessages())
                .hasSize(1)
                .hasEntrySatisfying("java.lang.NullPointerException", message -> assertThat(message).isEqualTo("A null pointer was thrown!"));
        assertThat(properties.getValidation().getCodes()).containsOnly(entry("NotBlank", "BLANK"), entry("password.Pattern", "WEAK_PASSWORD"));
        assertThat(properties.getValidation().getMessages()).containsOnly(entry("NotBlank", "Required"));
    }

}
