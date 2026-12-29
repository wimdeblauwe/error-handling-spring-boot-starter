package io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.*;
import jakarta.validation.ConstraintViolationException;
import org.assertj.core.api.AbstractStringAssert;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.springframework.beans.MutablePropertyValues;
import org.springframework.beans.TypeMismatchException;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.validation.BindException;
import org.springframework.validation.DataBinder;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import static io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorContexts.contextOf;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Uses only the auto-configuration, like an application does.
 */
class IncludeMessageTest {

    private static final String ILLEGAL_STATE_MESSAGE = "error.handling.messages[java.lang.IllegalStateException]=Configured";
    private static final String CONSTRAINT_VIOLATION_STATUS = "error.handling.http-statuses[jakarta.validation.ConstraintViolationException]=INTERNAL_SERVER_ERROR";

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class, ServletErrorHandlingConfiguration.class));

    @Test
    void messageOfServerErrorsIsHiddenByDefault() {
        assertMessage(contextRunner, new RuntimeException("Secret"), "Internal Server Error");
        assertMessage(contextRunner, new RuntimeException(), "Internal Server Error");
        assertMessage(contextRunner, new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Secret"), "Bad Gateway");
        assertMessage(contextRunner, new ResponseStatusException(HttpStatusCode.valueOf(599), "Secret"), null);
        assertMessage(contextRunner, new InternalAuthenticationServiceException("Secret"), "Internal Server Error");
        assertMessage(contextRunner.withPropertyValues(CONSTRAINT_VIOLATION_STATUS), new ConstraintViolationException(Set.of()), "Internal Server Error");

        assertMessage(contextRunner, new ResponseStatusException(HttpStatus.CONFLICT, "Taken"), "409 CONFLICT \"Taken\"");
        assertMessage(contextRunner.withPropertyValues(ILLEGAL_STATE_MESSAGE), new IllegalStateException("Secret"), "Configured");
    }

    @Test
    void messageCanAlwaysBeShown() {
        WebApplicationContextRunner always = contextRunner.withPropertyValues("error.handling.response.include-message=always");
        assertMessage(always, new RuntimeException("Not secret"), "Not secret");
        assertMessage(always, new RuntimeException(), null);
        assertMessage(always.withPropertyValues(CONSTRAINT_VIOLATION_STATUS), new ConstraintViolationException(Set.of()), "Validation failed. Error count: 0");
    }

    @Test
    void messageCanAlwaysBeHidden() {
        WebApplicationContextRunner never = contextRunner.withPropertyValues("error.handling.response.include-message=never");
        assertMessage(never, new RuntimeException("Secret"), "Internal Server Error");
        assertMessage(never, new ResponseStatusException(HttpStatus.CONFLICT, "Secret"), "Conflict");
        assertMessage(never, new ConstraintViolationException(Set.of()), "Bad Request");
        assertMessage(never.withPropertyValues(ILLEGAL_STATE_MESSAGE), new IllegalStateException("Secret"), "Configured");
    }

    @Test
    void unreadableBodiesAndTypeMismatchesHaveANeutralMessage() {
        Exception notReadable = new HttpMessageNotReadableException("JSON parse error: line 1", new MockHttpInputMessage(new byte[0]));
        TypeMismatchException typeMismatch = new TypeMismatchException("abc", Integer.class);
        assertMessage(contextRunner, notReadable, "The request body could not be read");
        assertMessage(contextRunner, typeMismatch, "The value could not be converted to the required type");
        assertMessage(contextRunner.withPropertyValues("error.handling.messages[org.springframework.beans.TypeMismatchException]=Configured"),
                      typeMismatch, "Configured");
        assertMessage(withHandler(response -> response.httpStatus(HttpStatus.BAD_REQUEST)), typeMismatch, "The value could not be converted to the required type");

        WebApplicationContextRunner always = contextRunner.withPropertyValues("error.handling.response.include-message=always");
        assertMessage(always, notReadable, "JSON parse error: line 1");
        assertMessage(always, typeMismatch, typeMismatch.getMessage());

        WebApplicationContextRunner never = contextRunner.withPropertyValues("error.handling.response.include-message=never");
        assertMessage(never, notReadable, "Bad Request");
    }

    @Test
    void messageThatWasGeneratedFromTheCauseIsReplaced() {
        ResponseStatusException conflict = new ResponseStatusException(HttpStatus.CONFLICT, "Taken");
        String message = "409 CONFLICT \"Taken\"";
        assertMessage(contextRunner, new RuntimeException(conflict), message);
        assertMessage(contextRunner, new RuntimeException(new IllegalStateException(conflict)), message);
        assertMessage(contextRunner, new RuntimeException("Own message", conflict), "Own message");
        assertMessage(contextRunner, new RuntimeException(null, conflict), null);
        assertMessage(contextRunner, new RuntimeException(new NotFoundException()), null);
        assertMessage(withHandler(response -> response.property("extra", 1)), new RuntimeException(conflict), message);

        WebApplicationContextRunner badRequest = contextRunner.withPropertyValues("error.handling.http-statuses[java.lang.IllegalStateException]=BAD_REQUEST");
        assertMessage(badRequest, new IllegalStateException(new TypeMismatchException("abc", Integer.class)),
                      "The value could not be converted to the required type");
        assertMessage(badRequest.withPropertyValues("error.handling.messages[java.lang.IllegalArgumentException]=Configured"),
                      new IllegalStateException(new IllegalArgumentException("Original")), "Configured");

        assertMessage(contextRunner.withPropertyValues("error.handling.response.include-message=always"),
                      new RuntimeException(conflict), conflict.toString());
    }

    @ResponseStatus(HttpStatus.NOT_FOUND)
    static class NotFoundException extends RuntimeException {
    }

    @Test
    void fieldOfTheWrongTypeHasANeutralMessage() {
        DataBinder binder = new DataBinder(new Filter(), "filter");
        binder.initDirectFieldAccess();
        binder.bind(new MutablePropertyValues(Map.of("size", "abc")));
        BindException exception = new BindException(binder.getBindingResult());

        assertFieldMessage(contextRunner, exception, message -> message.isEqualTo("could not be converted to the required type"));
        assertFieldMessage(contextRunner.withPropertyValues("error.handling.validation.messages[size.typeMismatch]=must be a number"),
                           exception, message -> message.isEqualTo("must be a number"));
        assertFieldMessage(contextRunner.withPropertyValues("error.handling.response.include-message=always"),
                           exception, message -> message.contains("java.lang.String"));
    }

    private static void assertFieldMessage(WebApplicationContextRunner contextRunner, Exception exception,
                                           Consumer<AbstractStringAssert<?>> assertion) {
        contextRunner.run(context -> {
            ApiErrorResponse response = context.getBean(ErrorHandlingFacade.class).handle(contextOf(exception));
            assertThat(response.getFieldErrors()).singleElement()
                                                 .satisfies(error -> assertion.accept(assertThat(error.getMessage())));
        });
    }

    static class Filter {
        int size;
    }

    @Test
    void messageIsHiddenAfterTheTypedHandlerRan() {
        assertMessage(withHandler(response -> response.httpStatus(HttpStatus.BAD_GATEWAY)), new ResponseStatusException(HttpStatus.CONFLICT, "Secret"), "Bad Gateway");
        assertMessage(withHandler(response -> response.httpStatus(HttpStatus.CONFLICT)), new RuntimeException("Taken"), "Taken");
        assertMessage(withHandler(response -> response.property("original", response.message())), new RuntimeException("Secret"), "Internal Server Error");
    }

    @Test
    void messageThatTheTypedHandlerSetsStaysVisible() {
        assertMessage(withHandler(response -> response.message("From handler")), new RuntimeException("Secret"), "From handler");
        // Also when it is the same text, because the handler chose it
        assertMessage(withHandler(response -> response.message(response.message())), new RuntimeException("Not secret"), "Not secret");
        assertMessage(withHandler(response -> response.message(null)), new RuntimeException("Secret"), null);
    }

    @Test
    void messageOfOtherHandlersAndCustomizersStaysVisible() {
        assertMessage(contextRunner.withBean(ApiExceptionHandler.class, () -> new ApiExceptionHandler() {
            @Override
            public boolean canHandle(ErrorContext context) {
                return true;
            }

            @Override
            public ApiErrorResponse handle(ErrorContext context) {
                return ApiErrorResponse.builder(HttpStatus.INTERNAL_SERVER_ERROR, "CODE").message(context.exception().getMessage()).build();
            }
        }), new RuntimeException("Not secret"), "Not secret");
        assertMessage(contextRunner.withBean(ApiErrorResponseCustomizer.class, () -> (response, context) -> response.message("From customizer")),
                      new RuntimeException("Secret"), "From customizer");
    }

    private WebApplicationContextRunner withHandler(Consumer<ApiErrorResponse.Builder> customization) {
        return contextRunner.withBean(TestHandler.class, () -> new TestHandler(customization));
    }

    private static void assertMessage(WebApplicationContextRunner contextRunner, Exception exception, @Nullable String message) {
        contextRunner.run(context -> assertThat(context.getBean(ErrorHandlingFacade.class).handle(contextOf(exception)).getMessage()).isEqualTo(message));
    }

    static class TestHandler extends TypedApiExceptionHandler<Exception> {
        private final Consumer<ApiErrorResponse.Builder> customization;

        TestHandler(Consumer<ApiErrorResponse.Builder> customization) {
            super(Exception.class);
            this.customization = customization;
        }

        @Override
        protected void customize(ApiErrorResponse.Builder response, Exception exception) {
            customization.accept(response);
        }
    }
}
