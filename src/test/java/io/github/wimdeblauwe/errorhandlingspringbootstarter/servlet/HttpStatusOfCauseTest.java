package io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiErrorResponse;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingFacade;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.TypedApiExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.TypeMismatchException;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.server.MethodNotAllowedException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorContexts.contextOf;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Uses only the auto-configuration, like an application does.
 */
class HttpStatusOfCauseTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class, ServletErrorHandlingConfiguration.class));

    @Test
    void annotationOrResponseStatusExceptionOfTheCauseIsUsed() {
        assertStatus(contextRunner, new RuntimeException(new NotFoundException()), HttpStatus.NOT_FOUND);
        assertStatus(contextRunner, new RuntimeException(new IllegalStateException(new NotFoundException())), HttpStatus.NOT_FOUND);
        assertStatus(contextRunner, new RuntimeException(new SpecialNotFoundException()), HttpStatus.NOT_FOUND);
        assertStatus(contextRunner, new RuntimeException(new ResponseStatusException(HttpStatus.CONFLICT)), HttpStatus.CONFLICT);
        // Also instead of the default status of a built-in handler, like Spring does
        assertStatus(contextRunner, new TypeMismatchException("42", Integer.class, new NotFoundException()), HttpStatus.NOT_FOUND);
    }

    @Test
    void headersOfTheCauseAreUsedTogetherWithItsStatus() {
        MethodNotAllowedException cause = new MethodNotAllowedException(HttpMethod.POST, List.of(HttpMethod.GET));

        assertThat(handle(contextRunner, new RuntimeException(cause)).getHeaders().get("Allow")).containsExactly("GET");
        // The exception itself, or the handler, has another status
        assertThat(handle(contextRunner, new ConflictException(cause)).getHeaders().isEmpty()).isTrue();
        assertThat(handle(contextRunner.withBean(IllegalStateHandler.class), new IllegalStateException(cause)).getHeaders().isEmpty()).isTrue();
        assertThat(handle(contextRunner, new BadCredentialsException("Bad credentials", cause)).getHeaders().isEmpty()).isTrue();
    }

    @Test
    void codeAndMessageAreThoseOfTheExceptionItself() {
        contextRunner.run(context -> {
            ApiErrorResponse response = context.getBean(ErrorHandlingFacade.class)
                                               .handle(contextOf(new IllegalStateException("Wrapper", new NotFoundException())));
            assertThat(response.getCode()).isEqualTo("ILLEGAL_STATE");
            assertThat(response.getMessage()).isEqualTo("Wrapper");
        });
    }

    @Test
    void statusOfTheExceptionItselfWins() {
        assertStatus(contextRunner, new ConflictException(new NotFoundException()), HttpStatus.CONFLICT);
        assertStatus(contextRunner, new ResponseStatusException(HttpStatus.BAD_GATEWAY, null, new NotFoundException()), HttpStatus.BAD_GATEWAY);
        assertStatus(contextRunner.withPropertyValues("error.handling.http-statuses[java.lang.IllegalStateException]=BAD_REQUEST"),
                     new IllegalStateException(new NotFoundException()), HttpStatus.BAD_REQUEST);
        assertStatus(contextRunner.withBean(IllegalStateHandler.class), new IllegalStateException(new NotFoundException()), HttpStatus.GONE);
    }

    @Test
    void statusInThePropertiesIsOnlyUsedForAnAnnotatedCause() {
        assertStatus(contextRunner.withPropertyValues("error.handling.http-statuses[java.lang.IllegalArgumentException]=BAD_REQUEST"),
                     new IllegalStateException(new IllegalArgumentException()), HttpStatus.INTERNAL_SERVER_ERROR);
        assertStatus(contextRunner.withPropertyValues("error.handling.http-statuses[" + NotFoundException.class.getName() + "]=GONE"),
                     new IllegalStateException(new NotFoundException()), HttpStatus.GONE);
    }

    @Test
    void superclassesOfTheCauseAreOnlyUsedWhenTheyAreMatched() {
        assertStatus(contextRunner.withPropertyValues("error.handling.match-superclasses=false"),
                     new RuntimeException(new SpecialNotFoundException()), HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @Test
    void causeOfASecurityExceptionIsNotUsed() {
        assertStatus(contextRunner, new BadCredentialsException("Bad credentials", new NotFoundException()), HttpStatus.UNAUTHORIZED);
    }

    @Test
    void exceptionsThatCauseEachOtherHaveTheDefaultStatus() {
        RuntimeException first = new RuntimeException();
        first.initCause(new RuntimeException(first));

        assertStatus(contextRunner, first, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    private static void assertStatus(WebApplicationContextRunner contextRunner, Exception exception, HttpStatus status) {
        assertThat(handle(contextRunner, exception).getHttpStatus()).isEqualTo(status);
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

    @ResponseStatus(HttpStatus.CONFLICT)
    static class ConflictException extends RuntimeException {
        ConflictException(Throwable cause) {
            super(cause);
        }
    }

    static class IllegalStateHandler extends TypedApiExceptionHandler<IllegalStateException> {
        IllegalStateHandler() {
            super(IllegalStateException.class);
        }

        @Override
        protected void customize(ApiErrorResponse.Builder response, IllegalStateException exception) {
            response.httpStatus(HttpStatus.GONE);
        }
    }
}
