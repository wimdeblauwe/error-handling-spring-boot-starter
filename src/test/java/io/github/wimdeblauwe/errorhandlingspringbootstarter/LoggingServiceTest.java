package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingProperties.LogDetail;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
class LoggingServiceTest {

    private ErrorHandlingProperties properties;
    private LoggingService loggingService;

    @SuppressWarnings("NullAway")
    @BeforeEach
    void setUp() {
        properties = new ErrorHandlingProperties();
    }

    @Nested
    class WhenFilterReturnsFalse {

        @SuppressWarnings("NullAway")
        @BeforeEach
        void setUp() {
            loggingService = new LoggingService(properties, List.of((errorResponse, exception) -> false));
        }

        @Test
        void shouldNotLog(CapturedOutput output) {
            ApiErrorResponse errorResponse = ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "TEST").message("Test message").build();
            RuntimeException exception = new RuntimeException("Test exception");

            loggingService.logException(errorResponse, exception);

            assertThat(output.getAll()).isEmpty();
        }
    }

    @Nested
    class WhenFilterUsesCustomLogic {

        @Test
        void shouldNotLogWhenFilterExcludesBasedOnErrorCode(CapturedOutput output) {
            LoggingServiceFilter filter = (errorResponse, exception) ->
                    !"IGNORED_ERROR".equals(errorResponse.getCode());
            loggingService = new LoggingService(properties, List.of(filter));

            ApiErrorResponse ignoredResponse = ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "IGNORED_ERROR").message("This should be ignored").build();
            ApiErrorResponse otherResponse = ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "OTHER").message("Other exception").build();
            RuntimeException exception = new RuntimeException("Exception for ignored error code");
            RuntimeException otherException = new RuntimeException("Other exception");

            loggingService.logException(ignoredResponse, exception);
            loggingService.logException(otherResponse, otherException);

            assertThat(output.getAll())
                    .doesNotContain("Exception for ignored error code")
                    .contains("Other exception");
        }

        @Test
        void shouldNotLogWhenFilterExcludesBasedOnExceptionType(CapturedOutput output) {
            LoggingServiceFilter filter = (errorResponse, exception) ->
                    !(exception instanceof IllegalStateException);
            loggingService = new LoggingService(properties, List.of(filter));

            ApiErrorResponse errorResponse = ApiErrorResponse.builder(HttpStatus.INTERNAL_SERVER_ERROR, "ERROR").message("Test message").build();
            IllegalStateException exception = new IllegalStateException("IllegalStateException should be filtered");
            RuntimeException otherException = new RuntimeException("This should be logged");

            loggingService.logException(errorResponse, exception);
            loggingService.logException(errorResponse, otherException);

            assertThat(output.getAll())
                    .doesNotContain("IllegalStateException should be filtered")
                    .contains("This should be logged");
        }
    }

    @Nested
    class WhenFilterReturnsTrue {

        @SuppressWarnings("NullAway")
        @BeforeEach
        void setUp() {
            loggingService = new LoggingService(properties, List.of((errorResponse, exception) -> true));
        }

        @Test
        void shouldLogWithFullStacktraceForConfiguredClass(CapturedOutput output) {
            properties.getLogging().setDetailByException(Map.of("java.lang.IllegalArgumentException", LogDetail.STACKTRACE));
            ApiErrorResponse errorResponse = ApiErrorResponse.builder(HttpStatus.INTERNAL_SERVER_ERROR, "TEST").message("Test message").build();
            IllegalArgumentException exception = new IllegalArgumentException("Test exception for configured class");

            loggingService.logException(errorResponse, exception);

            assertThat(output.getAll()).contains("Test exception for configured class");
            assertThat(output.getAll()).contains("java.lang.IllegalArgumentException");
        }

        @Test
        void shouldLogWithFullStacktraceForConfiguredHttpStatus(CapturedOutput output) {
            properties.getLogging().setDetailByHttpStatus(Map.of("500", LogDetail.STACKTRACE));
            ApiErrorResponse errorResponse = ApiErrorResponse.builder(HttpStatus.INTERNAL_SERVER_ERROR, "TEST").message("Test message").build();
            RuntimeException exception = new RuntimeException("Test exception for 500 status");

            loggingService.logException(errorResponse, exception);

            assertThat(output.getAll()).contains("Test exception for 500 status");
            assertThat(output.getAll()).contains("java.lang.RuntimeException");
        }

        @Test
        void shouldLogWithFullStacktraceForWildcardHttpStatus(CapturedOutput output) {
            properties.getLogging().setDetailByHttpStatus(Map.of("40x", LogDetail.STACKTRACE));
            ApiErrorResponse errorResponse = ApiErrorResponse.builder(HttpStatus.NOT_FOUND, "TEST").message("Test message").build();
            RuntimeException exception = new RuntimeException("Test exception for 40x wildcard");

            loggingService.logException(errorResponse, exception);

            assertThat(output.getAll()).contains("Test exception for 40x wildcard");
            assertThat(output.getAll()).contains("java.lang.RuntimeException");
        }

        @Test
        void shouldLogWithFullStacktraceForDoubleWildcardHttpStatus(CapturedOutput output) {
            properties.getLogging().setDetailByHttpStatus(Map.of("4xx", LogDetail.STACKTRACE));
            ApiErrorResponse errorResponse = ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "TEST").message("Test message").build();
            RuntimeException exception = new RuntimeException("Test exception for 4xx wildcard");

            loggingService.logException(errorResponse, exception);

            assertThat(output.getAll()).contains("Test exception for 4xx wildcard");
            assertThat(output.getAll()).contains("java.lang.RuntimeException");
        }

        @Test
        void shouldLogAtWarnLevelForConfiguredHttpStatus(CapturedOutput output) {
            properties.getLogging().setDetail(LogDetail.MESSAGE);
            properties.getLogging().setLevelByHttpStatus(Map.of("400", LogLevel.WARN));
            ApiErrorResponse errorResponse = ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "TEST").message("Test message").build();
            RuntimeException exception = new RuntimeException("Warn level message");

            loggingService.logException(errorResponse, exception);

            assertThat(output.getAll()).contains("WARN");
            assertThat(output.getAll()).contains("Warn level message");
        }

        @Test
        void shouldLogAtInfoLevelForWildcardHttpStatus(CapturedOutput output) {
            properties.getLogging().setDetail(LogDetail.MESSAGE);
            properties.getLogging().setLevelByHttpStatus(Map.of("40x", LogLevel.INFO));
            ApiErrorResponse errorResponse = ApiErrorResponse.builder(HttpStatus.NOT_FOUND, "TEST").message("Test message").build();
            RuntimeException exception = new RuntimeException("Info level message");

            loggingService.logException(errorResponse, exception);

            assertThat(output.getAll()).contains("INFO");
            assertThat(output.getAll()).contains("Info level message");
        }

        @Test
        void shouldLogAtDebugLevelForDoubleWildcardHttpStatus(CapturedOutput output) {
            properties.getLogging().setDetail(LogDetail.MESSAGE);
            properties.getLogging().setLevelByHttpStatus(Map.of("4xx", LogLevel.DEBUG));
            ApiErrorResponse errorResponse = ApiErrorResponse.builder(HttpStatus.CONFLICT, "TEST").message("Test message").build();
            RuntimeException exception = new RuntimeException("Debug level message");

            loggingService.logException(errorResponse, exception);

            assertThat(output.getAll()).contains("DEBUG");
            assertThat(output.getAll()).contains("Debug level message");
        }

        @Test
        void shouldNotLogWhenDetailIsNone(CapturedOutput output) {
            properties.getLogging().setDetail(LogDetail.NONE);
            ApiErrorResponse errorResponse = ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "TEST").message("Test message").build();
            RuntimeException exception = new RuntimeException("Should not be logged");

            loggingService.logException(errorResponse, exception);

            assertThat(output.getAll()).doesNotContain("Should not be logged");
        }

        @Test
        void shouldLogMessageOnlyWithoutStacktrace(CapturedOutput output) {
            properties.getLogging().setDetail(LogDetail.MESSAGE);
            ApiErrorResponse errorResponse = ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "TEST").message("Test message").build();
            RuntimeException exception = new RuntimeException("Message only test");

            loggingService.logException(errorResponse, exception);

            assertThat(output.getAll()).contains("Message only test");
            assertThat(output.getAll()).doesNotContain("at io.github.wimdeblauwe");
        }

        @Test
        void shouldLogWithStacktraceWhenConfigured(CapturedOutput output) {
            properties.getLogging().setDetail(LogDetail.STACKTRACE);
            ApiErrorResponse errorResponse = ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "TEST").message("Test message").build();
            RuntimeException exception = new RuntimeException("Stacktrace test");

            loggingService.logException(errorResponse, exception);

            assertThat(output.getAll()).contains("Stacktrace test");
            assertThat(output.getAll()).contains("java.lang.RuntimeException");
        }

        @Test
        void shouldNotLogRejectedValuesOfValidationErrors(CapturedOutput output) {
            BindException exception = new BindException(new Object(), "user");
            exception.addError(new FieldError("user", "password", "s3cret", false, new String[]{"Pattern"}, null, "must match \".{8,}\""));
            exception.addError(new FieldError("user", "age", "abc", true, new String[]{"typeMismatch"}, null, "For input string: \"abc\""));
            exception.addError(new FieldError("user", "tags[a\nb]", "x", false, new String[]{"Size"}, null, "too short"));
            exception.addError(new ObjectError("user", new String[]{"ValidUser"}, null, "Invalid user"));

            loggingService.logException(ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED").message("Test message").build(), exception);

            assertThat(output.getAll())
                    .contains("Validation failed for object='user'. Error count: 4 ["
                                      + "password: must match \".{8,}\" (Pattern), "
                                      + "age: could not be converted to the required type (typeMismatch), "
                                      + "tags[a b]: too short (Size), "
                                      + "Invalid user (ValidUser)]")
                    .doesNotContain("s3cret", "abc");
        }

        @Test
        void shouldDefaultToErrorLevelWhenNoLogLevelConfigured(CapturedOutput output) {
            ApiErrorResponse errorResponse = ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "TEST").message("Test message").build();
            RuntimeException exception = new RuntimeException("Default error level");

            loggingService.logException(errorResponse, exception);

            assertThat(output.getAll()).contains("ERROR");
            assertThat(output.getAll()).contains("Default error level");
            assertThat(output.getAll()).doesNotContain("at io.github.wimdeblauwe");
        }

        @Test
        void shouldUseExactStatusMatchBeforeWildcard(CapturedOutput output) {
            properties.getLogging().setDetail(LogDetail.MESSAGE);
            properties.getLogging().setLevelByHttpStatus(Map.of("400", LogLevel.WARN, "4xx", LogLevel.DEBUG));
            ApiErrorResponse errorResponse = ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "TEST").message("Test message").build();
            RuntimeException exception = new RuntimeException("Exact match test");

            loggingService.logException(errorResponse, exception);

            assertThat(output.getAll()).contains("WARN");
            assertThat(output.getAll()).doesNotContain("DEBUG");
        }

        @Test
        void exceptionClassWinsOverHttpStatus(CapturedOutput output) {
            properties.getLogging().setDetail(LogDetail.NONE);
            properties.getLogging().setDetailByHttpStatus(Map.of("400", LogDetail.STACKTRACE));
            properties.getLogging().setDetailByException(Map.of("java.lang.IllegalStateException", LogDetail.MESSAGE));
            properties.getLogging().setLevel(LogLevel.INFO);
            properties.getLogging().setLevelByHttpStatus(Map.of("400", LogLevel.DEBUG));
            properties.getLogging().setLevelByException(Map.of("java.lang.IllegalStateException", LogLevel.WARN));

            loggingService.logException(ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "TEST").build(), new IllegalStateException("By exception"));

            assertThat(output.getAll()).contains("WARN", "By exception")
                                       .doesNotContain("at io.github.wimdeblauwe");
        }

        @Test
        void generalLevelIsUsedForAllExceptions(CapturedOutput output) {
            properties.getLogging().setLevel(LogLevel.INFO);

            loggingService.logException(ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "TEST").build(), new RuntimeException("General level"));

            assertThat(output.getAll()).contains("INFO", "General level");
        }

        @Test
        void superclassesAreOnlyUsedWhenTheyAreMatched(CapturedOutput output) {
            properties.getLogging().setDetailByException(Map.of("java.lang.RuntimeException", LogDetail.NONE));
            ApiErrorResponse errorResponse = ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "TEST").build();

            properties.setMatchSuperclasses(false);
            loggingService.logException(errorResponse, new IllegalStateException("Exact match"));
            properties.setMatchSuperclasses(true);
            loggingService.logException(errorResponse, new IllegalStateException("Superclass match"));

            assertThat(output.getAll()).contains("Exact match")
                                       .doesNotContain("Superclass match");
        }
    }
}
