package io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Size;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.validation.beanvalidation.MethodValidationAdapter;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Uses only the auto-configuration, like an application does.
 */
class LogLineTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class, ServletErrorHandlingConfiguration.class));
    private final Logger logger = (Logger) LoggerFactory.getLogger("io.github.wimdeblauwe.errorhandlingspringbootstarter.LoggingService");
    private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

    @BeforeEach
    void startAppender() {
        appender.start();
        logger.addAppender(appender);
    }

    @AfterEach
    void removeAppender() {
        logger.detachAppender(appender);
    }

    @Test
    void lineShowsTheRequestTheStatusTheCodeAndTheOriginalMessage() {
        assertThat(log(contextRunner, new ResponseStatusException(HttpStatus.CONFLICT, "Name is taken")).getFormattedMessage())
                .isEqualTo("POST /users failed with 409 RESPONSE_STATUS: 409 CONFLICT \"Name is taken\" (ResponseStatusException)");
        // Also when the response hides it
        assertThat(log(contextRunner.withPropertyValues("error.handling.response.include-message=never", "error.handling.logging.detail=message"),
                       new IllegalStateException("No connection")).getFormattedMessage())
                .isEqualTo("POST /users failed with 500 ILLEGAL_STATE: No connection (IllegalStateException)");
        assertThat(log(contextRunner.withPropertyValues("error.handling.logging.detail=message"), new IllegalStateException()).getFormattedMessage())
                .isEqualTo("POST /users failed with 500 ILLEGAL_STATE (IllegalStateException)");
    }

    @Test
    void lineHasNoLineBreaksAndPlaceholdersAreNotReplaced() {
        assertThat(log(contextRunner, new ResponseStatusException(HttpStatus.CONFLICT, "{} a\r\nb\u2028c\u001b[31m")).getFormattedMessage())
                .isEqualTo("POST /users failed with 409 RESPONSE_STATUS: 409 CONFLICT \"{} a b c [31m\" (ResponseStatusException)");
    }

    @Test
    void statusCodeAndPathAreSeparateFields() {
        assertThat(log(contextRunner, new ResponseStatusException(HttpStatus.CONFLICT)).getKeyValuePairs())
                .extracting(pair -> pair.key, pair -> pair.value)
                .containsExactly(tuple("status", 409), tuple("code", "RESPONSE_STATUS"), tuple("path", "/users"));
    }

    @Test
    void stackTraceIsLoggedWithoutRepeatingTheMessage() {
        ILoggingEvent event = log(contextRunner.withPropertyValues("error.handling.logging.detail=stacktrace"), new IllegalStateException("No connection"));

        assertThat(event.getFormattedMessage()).isEqualTo("POST /users failed with 500 ILLEGAL_STATE (IllegalStateException)");
        assertThat(event.getThrowableProxy().getMessage()).isEqualTo("No connection");
    }

    @Test
    void rejectedValuesAreOnlyLoggedOnRequest() {
        BindException exception = createBindException();

        for (String includeMessage : new String[]{"always", "client-errors"}) {
            assertThat(log(contextRunner.withPropertyValues("error.handling.response.include-message=" + includeMessage), exception).getFormattedMessage())
                    .isEqualTo("POST /users failed with 400 VALIDATION_FAILED: 2 errors: password too short [INVALID_SIZE]; "
                                       + "age could not be converted to the required type [typeMismatch] (BindException)");
        }
        assertThat(log(contextRunner.withPropertyValues("error.handling.logging.include-rejected-value=true"), exception).getFormattedMessage())
                .contains("password too short [INVALID_SIZE] rejected value: s3cret; age ", "[typeMismatch] rejected value: abc");
    }

    @Test
    void errorsAreLoggedWhenTheResponseDoesNotHaveThem() {
        assertThat(log(contextRunner.withBean(ValidationHandler.class), createBindException()).getFormattedMessage())
                .contains(": 2 errors: password too short [Size]; age could not be converted to the required type [typeMismatch] (")
                .doesNotContain("s3cret", "abc");
        assertThat(log(contextRunner.withBean(ApiErrorResponseCustomizer.class, () -> (response, context) -> response.fieldErrors(List.of())),
                       createBindException()).getFormattedMessage())
                .contains(": 2 errors: password too short [INVALID_SIZE]");
    }

    @Test
    void longListOfErrorsIsCutOff() {
        BindException exception = new BindException(new Object(), "user");
        IntStream.rangeClosed(1, 15).forEach(i -> exception.addError(
                new FieldError("user", "field" + i, null, false, new String[]{"NotNull"}, null, "is missing")));

        assertThat(log(contextRunner, exception).getFormattedMessage())
                .contains(": 15 errors: field1 is missing", "field10 is missing [REQUIRED_NOT_NULL]; and 5 more (BindException)")
                .doesNotContain("field11");
    }

    @Test
    void invalidMethodParameterAndReturnValueAreDescribed() throws NoSuchMethodException {
        Method method = Users.class.getMethod("find", int.class);
        MethodValidationAdapter validator = new MethodValidationAdapter();

        assertThat(log(contextRunner, new HandlerMethodValidationException(
                validator.validateArguments(new Users(), method, null, new Object[]{101}, new Class<?>[0]))).getFormattedMessage())
                .isEqualTo("POST /users failed with 400 VALIDATION_FAILED: 1 error: size must be less than or equal to 100 "
                                   + "[VALUE_GREATER_THAN_MAX] (HandlerMethodValidationException)");
        assertThat(log(contextRunner, new HandlerMethodValidationException(
                validator.validateReturnValue(new Users(), method, null, "abc", new Class<?>[0]))).getFormattedMessage())
                .isEqualTo("POST /users failed with 500 VALIDATION_FAILED: 1 error: size must be between 0 and 2 "
                                   + "[Size] (HandlerMethodValidationException)");
    }

    private ILoggingEvent log(WebApplicationContextRunner contextRunner, Exception exception) {
        appender.list.clear();
        contextRunner.run(context -> context.getBean(ErrorHandlingFacade.class)
                                            .handle(ErrorContext.of(exception, HttpMethod.POST, "/users", Locale.ENGLISH)));
        assertThat(appender.list).hasSize(1);
        return appender.list.get(0);
    }

    private static BindException createBindException() {
        BindException exception = new BindException(new Object(), "user");
        exception.addError(new FieldError("user", "password", "s3cret", false, new String[]{"Size"}, null, "too short"));
        exception.addError(new FieldError("user", "age", "abc", true, new String[]{"typeMismatch"}, null, "For input string: \"abc\""));
        return exception;
    }

    static class ValidationHandler extends TypedApiExceptionHandler<BindException> {
        ValidationHandler() {
            super(BindException.class);
        }

        @Override
        protected void customize(ApiErrorResponse.Builder response, BindException exception) {
            response.httpStatus(HttpStatus.BAD_REQUEST);
        }
    }

    public static class Users {
        @Size(max = 2)
        public String find(@Max(100) int size) {
            return "";
        }
    }
}
