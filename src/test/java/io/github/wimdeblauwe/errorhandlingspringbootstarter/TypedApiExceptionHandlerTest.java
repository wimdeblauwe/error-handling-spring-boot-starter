package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.reactive.ReactiveErrorHandlingConfiguration;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet.ServletErrorHandlingConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.http.codec.autoconfigure.CodecsAutoConfiguration;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.ReactiveWebApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webflux.autoconfigure.WebFluxAutoConfiguration;
import org.springframework.context.ApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.server.ResponseStatusException;

import static io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorContexts.contextOf;
import static org.assertj.core.api.Assertions.*;

/**
 * Uses only the auto-configuration, like an application does.
 */
@ExtendWith(OutputCaptureExtension.class)
class TypedApiExceptionHandlerTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class, ServletErrorHandlingConfiguration.class));

    @Test
    void handlerOnlyChangesWhatIsSpecial() {
        contextRunner.withBean(PaymentFailedHandler.class)
                     .run(context -> assertPaymentFailedResponse(handle(context, new PaymentFailedException())));
    }

    @Test
    void handlerWorksInWebFlux() {
        new ReactiveWebApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class,
                                                         CodecsAutoConfiguration.class,
                                                         WebFluxAutoConfiguration.class,
                                                         ReactiveErrorHandlingConfiguration.class))
                .withBean(PaymentFailedHandler.class)
                .run(context -> assertPaymentFailedResponse(handle(context, new PaymentFailedException())));
    }

    private static void assertPaymentFailedResponse(ApiErrorResponse response) {
        assertThat(response.getHttpStatus()).isEqualTo(HttpStatus.BAD_GATEWAY);
        assertThat(response.getCode()).isEqualTo("PAYMENT_FAILED");
        assertThat(response.getMessage()).isEqualTo("Payment failed");
        assertThat(response.getProperties()).containsExactly(entry("paymentId", 42), entry("provider", "Bank"));
    }

    @Test
    void handlerIsUsedForSubclassesOnly() {
        contextRunner.withBean(PaymentFailedHandler.class)
                     .run(context -> {
                         assertThat(handle(context, new CardExpiredException()).getHttpStatus()).isEqualTo(HttpStatus.BAD_GATEWAY);
                         assertThat(handle(context, new RuntimeException()).getHttpStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
                     });
    }

    @Test
    void propertiesWinOverTheHandler() {
        String name = PaymentFailedException.class.getName();
        contextRunner.withBean(ChangeEverythingHandler.class)
                     .withPropertyValues("error.handling.http-statuses[" + name + "]=I_AM_A_TEAPOT",
                                         "error.handling.codes[" + name + "]=CODE_FROM_PROPERTIES",
                                         "error.handling.messages[" + name + "]=Message from properties")
                     .run(context -> assertStatusCodeAndMessage(handle(context, new PaymentFailedException()),
                                                                HttpStatus.I_AM_A_TEAPOT, "CODE_FROM_PROPERTIES", "Message from properties"));
    }

    @Test
    void annotationsWinOverTheHandler() {
        contextRunner.withBean(ChangeEverythingHandler.class)
                     .run(context -> assertStatusCodeAndMessage(handle(context, new AnnotatedException()),
                                                                HttpStatus.CONFLICT, "CODE_FROM_ANNOTATION", "Message from handler"));
    }

    @Test
    void handlerWinsOverTheStatusInTheException() {
        contextRunner.withBean(ChangeEverythingHandler.class)
                     .run(context -> assertStatusCodeAndMessage(handle(context, new ResponseStatusException(HttpStatus.NOT_FOUND)),
                                                                HttpStatus.BAD_GATEWAY, "CODE_FROM_HANDLER", "Message from handler"));
    }

    @Test
    void handlerWinsOverTheBuiltInHandlerAndCode() {
        contextRunner.withBean(ChangeEverythingHandler.class)
                     .run(context -> assertStatusCodeAndMessage(handle(context, new MissingServletRequestParameterException("name", "String")),
                                                                HttpStatus.BAD_GATEWAY, "CODE_FROM_HANDLER", "Message from handler"));
    }

    @Test
    void configurationOfASuperclassDoesNotReplaceTheBuiltInCode() {
        contextRunner.withBean(NoChangesHandler.class)
                     .withPropertyValues("error.handling.search-super-class-hierarchy=true", "error.handling.codes[java.lang.Exception]=GENERIC")
                     .run(context -> {
                         assertThat(handle(context, new MissingServletRequestParameterException("name", "String")).getCode()).isEqualTo("VALIDATION_FAILED");
                         assertThat(handle(context, new PaymentFailedException()).getCode()).isEqualTo("GENERIC");
                     });
    }

    @Test
    void customizersRunAfterTheHandler() {
        contextRunner.withBean(PaymentFailedHandler.class)
                     .withBean(ApiErrorResponseCustomizer.class, () -> (response, context) -> response.message(response.httpStatus() + " from " + response.properties().get("provider")))
                     .run(context -> assertThat(handle(context, new PaymentFailedException()).getMessage()).isEqualTo("502 BAD_GATEWAY from Bank"));
    }

    @Test
    void failingHandlerDoesNotHideTheOriginalException(CapturedOutput output) {
        contextRunner.withBean(FailingHandler.class)
                     .run(context -> {
                         ApiErrorResponse response = handle(context, new PaymentFailedException());

                         assertStatusCodeAndMessage(response, HttpStatus.INTERNAL_SERVER_ERROR, "PAYMENT_FAILED", "Payment failed");
                         assertThat(response.getProperties()).containsExactly(entry("paymentId", 42));
                         assertThat(output).contains("Error in handler", "Payment failed");
                     });
    }

    @Test
    void handlerCanBeTestedWithoutSpring() {
        ApiErrorResponse.Builder response = ApiErrorResponse.builder(HttpStatus.INTERNAL_SERVER_ERROR, "PAYMENT_FAILED");

        new PaymentFailedHandler().customize(response, new PaymentFailedException());

        assertThat(response.httpStatus()).isEqualTo(HttpStatus.BAD_GATEWAY);
        assertThat(response.properties()).containsExactly(entry("provider", "Bank"));
    }

    @Test
    void handleExplainsThatTheHandlerMustBeABean() {
        assertThatIllegalStateException().isThrownBy(() -> new PaymentFailedHandler().handle(contextOf(new PaymentFailedException())))
                                         .withMessageContaining("PaymentFailedHandler must be a Spring bean");
    }

    private static ApiErrorResponse handle(ApplicationContext context, Exception exception) {
        return context.getBean(ErrorHandlingFacade.class).handle(contextOf(exception));
    }

    private static void assertStatusCodeAndMessage(ApiErrorResponse response, HttpStatus httpStatus, String code, String message) {
        assertThat(response.getHttpStatus()).isEqualTo(httpStatus);
        assertThat(response.getCode()).isEqualTo(code);
        assertThat(response.getMessage()).isEqualTo(message);
    }

    static class PaymentFailedException extends RuntimeException {
        @ResponseErrorProperty
        private final int paymentId = 42;

        PaymentFailedException() {
            super("Payment failed");
        }

        String getProvider() {
            return "Bank";
        }
    }

    static class CardExpiredException extends PaymentFailedException {
    }

    @ResponseStatus(HttpStatus.CONFLICT)
    @ResponseErrorCode("CODE_FROM_ANNOTATION")
    static class AnnotatedException extends RuntimeException {
    }

    static class PaymentFailedHandler extends TypedApiExceptionHandler<PaymentFailedException> {
        PaymentFailedHandler() {
            super(PaymentFailedException.class);
        }

        @Override
        protected void customize(ApiErrorResponse.Builder response, PaymentFailedException exception) {
            response.httpStatus(HttpStatus.BAD_GATEWAY)
                    .property("provider", exception.getProvider());
        }
    }

    static class ChangeEverythingHandler extends TypedApiExceptionHandler<Exception> {
        ChangeEverythingHandler() {
            super(Exception.class);
        }

        @Override
        protected void customize(ApiErrorResponse.Builder response, Exception exception) {
            response.httpStatus(HttpStatus.BAD_GATEWAY).code("CODE_FROM_HANDLER").message("Message from handler");
        }
    }

    static class NoChangesHandler extends TypedApiExceptionHandler<Exception> {
        NoChangesHandler() {
            super(Exception.class);
        }

        @Override
        protected void customize(ApiErrorResponse.Builder response, Exception exception) {
            // Only the values from the library
        }
    }

    static class FailingHandler extends TypedApiExceptionHandler<PaymentFailedException> {
        FailingHandler() {
            super(PaymentFailedException.class);
        }

        @Override
        protected void customize(ApiErrorResponse.Builder response, PaymentFailedException exception) {
            response.message("Half finished").property("halfFinished", true);
            throw new IllegalStateException("Error in handler");
        }
    }
}
