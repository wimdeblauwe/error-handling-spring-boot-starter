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
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;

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

            logException(errorResponse, exception);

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

            logException(ignoredResponse, exception);
            logException(otherResponse, otherException);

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

            logException(errorResponse, exception);
            logException(errorResponse, otherException);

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

            logException(errorResponse, exception);

            assertThat(output.getAll()).contains("Test exception for configured class");
            assertThat(output.getAll()).contains("java.lang.IllegalArgumentException");
        }

        @Test
        void shouldLogWithFullStacktraceForConfiguredHttpStatus(CapturedOutput output) {
            properties.getLogging().setDetailByHttpStatus(Map.of("500", LogDetail.STACKTRACE));
            ApiErrorResponse errorResponse = ApiErrorResponse.builder(HttpStatus.INTERNAL_SERVER_ERROR, "TEST").message("Test message").build();
            RuntimeException exception = new RuntimeException("Test exception for 500 status");

            logException(errorResponse, exception);

            assertThat(output.getAll()).contains("Test exception for 500 status");
            assertThat(output.getAll()).contains("java.lang.RuntimeException");
        }

        @Test
        void shouldLogWithFullStacktraceForWildcardHttpStatus(CapturedOutput output) {
            properties.getLogging().setDetailByHttpStatus(Map.of("40x", LogDetail.STACKTRACE));
            ApiErrorResponse errorResponse = ApiErrorResponse.builder(HttpStatus.NOT_FOUND, "TEST").message("Test message").build();
            RuntimeException exception = new RuntimeException("Test exception for 40x wildcard");

            logException(errorResponse, exception);

            assertThat(output.getAll()).contains("Test exception for 40x wildcard");
            assertThat(output.getAll()).contains("java.lang.RuntimeException");
        }

        @Test
        void shouldLogWithFullStacktraceForDoubleWildcardHttpStatus(CapturedOutput output) {
            properties.getLogging().setDetailByHttpStatus(Map.of("4xx", LogDetail.STACKTRACE));
            ApiErrorResponse errorResponse = ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "TEST").message("Test message").build();
            RuntimeException exception = new RuntimeException("Test exception for 4xx wildcard");

            logException(errorResponse, exception);

            assertThat(output.getAll()).contains("Test exception for 4xx wildcard");
            assertThat(output.getAll()).contains("java.lang.RuntimeException");
        }

        @Test
        void shouldLogAtWarnLevelForConfiguredHttpStatus(CapturedOutput output) {
            properties.getLogging().setDetail(LogDetail.MESSAGE);
            properties.getLogging().setLevelByHttpStatus(Map.of("400", LogLevel.WARN));
            ApiErrorResponse errorResponse = ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "TEST").message("Test message").build();
            RuntimeException exception = new RuntimeException("Warn level message");

            logException(errorResponse, exception);

            assertThat(output.getAll()).contains("WARN");
            assertThat(output.getAll()).contains("Warn level message");
        }

        @Test
        void shouldLogAtInfoLevelForWildcardHttpStatus(CapturedOutput output) {
            properties.getLogging().setDetail(LogDetail.MESSAGE);
            properties.getLogging().setLevelByHttpStatus(Map.of("40x", LogLevel.INFO));
            ApiErrorResponse errorResponse = ApiErrorResponse.builder(HttpStatus.NOT_FOUND, "TEST").message("Test message").build();
            RuntimeException exception = new RuntimeException("Info level message");

            logException(errorResponse, exception);

            assertThat(output.getAll()).contains("INFO");
            assertThat(output.getAll()).contains("Info level message");
        }

        @Test
        void shouldLogAtDebugLevelForDoubleWildcardHttpStatus(CapturedOutput output) {
            properties.getLogging().setDetail(LogDetail.MESSAGE);
            properties.getLogging().setLevelByHttpStatus(Map.of("4xx", LogLevel.DEBUG));
            ApiErrorResponse errorResponse = ApiErrorResponse.builder(HttpStatus.CONFLICT, "TEST").message("Test message").build();
            RuntimeException exception = new RuntimeException("Debug level message");

            logException(errorResponse, exception);

            assertThat(output.getAll()).contains("DEBUG");
            assertThat(output.getAll()).contains("Debug level message");
        }

        @Test
        void shouldNotLogWhenDetailIsNone(CapturedOutput output) {
            properties.getLogging().setDetail(LogDetail.NONE);
            ApiErrorResponse errorResponse = ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "TEST").message("Test message").build();
            RuntimeException exception = new RuntimeException("Should not be logged");

            logException(errorResponse, exception);

            assertThat(output.getAll()).doesNotContain("Should not be logged");
        }

        @Test
        void shouldLogMessageOnlyWithoutStacktrace(CapturedOutput output) {
            properties.getLogging().setDetail(LogDetail.MESSAGE);
            ApiErrorResponse errorResponse = ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "TEST").message("Test message").build();
            RuntimeException exception = new RuntimeException("Message only test");

            logException(errorResponse, exception);

            assertThat(output.getAll()).contains("Message only test");
            assertThat(output.getAll()).doesNotContain("at io.github.wimdeblauwe");
        }

        @Test
        void shouldLogWithStacktraceWhenConfigured(CapturedOutput output) {
            properties.getLogging().setDetail(LogDetail.STACKTRACE);
            ApiErrorResponse errorResponse = ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "TEST").message("Test message").build();
            RuntimeException exception = new RuntimeException("Stacktrace test");

            logException(errorResponse, exception);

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

            logException(ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED").message("Test message").build(), exception);

            assertThat(output.getAll())
                    .contains("GET /test failed with 400 VALIDATION_FAILED: 4 errors: "
                                      + "password must match \".{8,}\" [Pattern]; "
                                      + "age could not be converted to the required type [typeMismatch]; "
                                      + "tags[a b] too short [Size]; "
                                      + "Invalid user [ValidUser] (BindException)")
                    .doesNotContain("s3cret", "abc");
        }

        @Test
        void clientErrorsAreOneLineOnWarnByDefault(CapturedOutput output) {
            logException(ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "TEST").build(), new RuntimeException("Default for 4xx"));

            assertThat(output.getAll()).contains("WARN", "Default for 4xx")
                                       .doesNotContain("ERROR", "at io.github.wimdeblauwe");
        }

        @Test
        void serverErrorsHaveAStackTraceOnErrorByDefault(CapturedOutput output) {
            logException(ApiErrorResponse.builder(HttpStatus.BAD_GATEWAY, "TEST").build(), new RuntimeException("Default for 5xx"));

            assertThat(output.getAll()).contains("ERROR", "java.lang.RuntimeException: Default for 5xx", "at io.github.wimdeblauwe");
        }

        @Test
        void settingsWinOverTheDefaultForTheStatus(CapturedOutput output) {
            properties.getLogging().setDetail(LogDetail.MESSAGE);
            properties.getLogging().setLevel(LogLevel.INFO);

            logException(ApiErrorResponse.builder(HttpStatus.INTERNAL_SERVER_ERROR, "TEST").build(), new RuntimeException("Own settings"));

            assertThat(output.getAll()).contains("INFO", "Own settings")
                                       .doesNotContain("at io.github.wimdeblauwe");
        }

        @Test
        void disconnectedClientIsOneLineOnWarn(CapturedOutput output) {
            logException(ApiErrorResponse.builder(HttpStatus.INTERNAL_SERVER_ERROR, "TEST").build(), new AsyncRequestNotUsableException("Broken pipe"));

            assertThat(output.getAll()).contains("WARN", "Broken pipe")
                                       .doesNotContain("at io.github.wimdeblauwe");
        }

        @Test
        void shouldUseExactStatusMatchBeforeWildcard(CapturedOutput output) {
            properties.getLogging().setDetail(LogDetail.MESSAGE);
            properties.getLogging().setLevelByHttpStatus(Map.of("400", LogLevel.WARN, "4xx", LogLevel.DEBUG));
            ApiErrorResponse errorResponse = ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "TEST").message("Test message").build();
            RuntimeException exception = new RuntimeException("Exact match test");

            logException(errorResponse, exception);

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

            logException(ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "TEST").build(), new IllegalStateException("By exception"));

            assertThat(output.getAll()).contains("WARN", "By exception")
                                       .doesNotContain("at io.github.wimdeblauwe");
        }

        @Test
        void generalLevelIsUsedForAllExceptions(CapturedOutput output) {
            properties.getLogging().setLevel(LogLevel.INFO);

            logException(ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "TEST").build(), new RuntimeException("General level"));

            assertThat(output.getAll()).contains("INFO", "General level");
        }

        @Test
        void superclassesAreOnlyUsedWhenTheyAreMatched(CapturedOutput output) {
            properties.getLogging().setDetailByException(Map.of("java.lang.RuntimeException", LogDetail.NONE));
            ApiErrorResponse errorResponse = ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "TEST").build();

            properties.setMatchSuperclasses(false);
            logException(errorResponse, new IllegalStateException("Exact match"));
            properties.setMatchSuperclasses(true);
            logException(errorResponse, new IllegalStateException("Superclass match"));

            assertThat(output.getAll()).contains("Exact match")
                                       .doesNotContain("Superclass match");
        }
    }

    private void logException(ApiErrorResponse errorResponse, Throwable exception) {
        loggingService.logException(ErrorContexts.contextOf(exception), errorResponse, errorResponse);
    }
}
