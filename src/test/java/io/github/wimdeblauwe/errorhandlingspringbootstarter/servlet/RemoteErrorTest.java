package io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiErrorResponse;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiErrorResponseCustomizer;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingFacade;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.RemoteErrorCustomizer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorContexts.contextOf;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Uses only the auto-configuration, like an application does.
 */
class RemoteErrorTest {
    private static final String USER_NOT_FOUND = "{\"code\":\"USER_NOT_FOUND\",\"message\":\"Could not find user 123\"}";
    private static final String RAW_MESSAGE = "404 : \"the remote body\"";
    private static final String NEUTRAL_MESSAGE = "The call to another service failed";
    private static final String INCLUDE = "error.handling.response.include-remote-error=true";

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class, ServletErrorHandlingConfiguration.class));

    @Test
    void allFailedCallsHaveTheSameStatusAndCode() {
        for (Exception exception : failedCalls()) {
            assertJson(contextRunner, exception, 500, "{\"code\":\"REMOTE_CALL_FAILED\",\"message\":\"Internal Server Error\"}");
            assertJson(contextRunner.withPropertyValues("error.handling.remote-calls.http-status=bad_gateway",
                                                        "error.handling.remote-calls.code=BACKEND_ERROR",
                                                        "error.handling.default-code-strategy=FULLY_QUALIFIED_NAME"),
                       exception, 502, "{\"code\":\"BACKEND_ERROR\",\"message\":\"Bad Gateway\"}");
        }
    }

    @Test
    void settingsOfTheExceptionClassWin() {
        String name = RestClientResponseException.class.getName();
        assertJson(contextRunner.withPropertyValues("error.handling.remote-calls.http-status=bad_gateway",
                                                    "error.handling.http-statuses[" + name + "]=gateway_timeout",
                                                    "error.handling.codes[" + name + "]=CONFIGURED",
                                                    "error.handling.messages[" + name + "]=Configured")
                                .withBean(RemoteErrorCustomizer.class, () -> (response, remoteError) -> response.httpStatus(HttpStatus.NOT_FOUND)
                                                                                                                .code("CUSTOMIZED")
                                                                                                                .message("Customized")),
                   restClientException(USER_NOT_FOUND), 504, "{\"code\":\"CONFIGURED\",\"message\":\"Configured\"}");
    }

    @Test
    void exceptionClassOfTheApplicationKeepsItsOwnCodeAndMessage() {
        assertJson(contextRunner.withPropertyValues("error.handling.remote-calls.message=Backend failed"),
                   new PaymentNotFoundException(), 404, "{\"code\":\"PAYMENT_NOT_FOUND\",\"message\":\"404 No such payment\"}");
    }

    @Test
    void messageOfAllFailedCallsCanBeSet() {
        WebApplicationContextRunner message = contextRunner.withPropertyValues("error.handling.remote-calls.message=Backend failed");
        for (Exception exception : failedCalls()) {
            for (String includeMessage : List.of("always", "client-errors", "never")) {
                WebApplicationContextRunner runner = message.withPropertyValues("error.handling.response.include-message=" + includeMessage);
                assertJson(runner, exception, 500, "{\"code\":\"REMOTE_CALL_FAILED\",\"message\":\"Backend failed\"}");
                assertJson(runner.withPropertyValues("error.handling.remote-calls.http-status=conflict"), exception, 409,
                           "{\"code\":\"REMOTE_CALL_FAILED\",\"message\":\"Backend failed\"}");
            }
        }
        assertThat(handle(message, new IllegalStateException("Secret")).getMessage()).isEqualTo("Internal Server Error");
        assertThat(handle(contextRunner.withPropertyValues("error.handling.remote-calls.message="), restClientException(USER_NOT_FOUND)).getMessage())
                .isEqualTo("Internal Server Error");
    }

    @Test
    void customizerAndMessageOfTheExceptionClassWinOverTheMessageOfAllFailedCalls() {
        WebApplicationContextRunner message = contextRunner.withPropertyValues("error.handling.remote-calls.message=Backend failed");
        assertThat(handle(message.withPropertyValues("error.handling.messages[" + RestClientResponseException.class.getName() + "]=Configured"),
                          restClientException(USER_NOT_FOUND)).getMessage()).isEqualTo("Configured");
        assertThat(handle(message.withBean(RemoteErrorCustomizer.class, () -> (response, remoteError) -> response.message("Customized")),
                          restClientException(USER_NOT_FOUND)).getMessage()).isEqualTo("Customized");
        assertThat(handle(message.withBean(RemoteErrorCustomizer.class, () -> (response, remoteError) -> response.code("CUSTOMIZED")),
                          restClientException(USER_NOT_FOUND)).getMessage()).isEqualTo("Backend failed");
    }

    @Test
    void bodyOfTheOtherServiceIsNotInTheMessage() {
        WebApplicationContextRunner copyStatus = contextRunner.withBean(RemoteErrorCustomizer.class,
                                                                        () -> (response, remoteError) -> response.httpStatus(remoteError.httpStatus()));
        assertJson(copyStatus, restClientException(USER_NOT_FOUND), 404, "{\"code\":\"REMOTE_CALL_FAILED\",\"message\":\"" + NEUTRAL_MESSAGE + "\"}");

        WebApplicationContextRunner badRequest = contextRunner.withPropertyValues("error.handling.http-statuses[java.lang.RuntimeException]=bad_request",
                                                                                  "error.handling.http-statuses[java.lang.Exception]=bad_request");
        assertThat(handle(badRequest, new RuntimeException(restClientException(USER_NOT_FOUND))).getMessage()).isEqualTo(NEUTRAL_MESSAGE);

        assertThat(handle(copyStatus.withPropertyValues("error.handling.response.include-message=always"), restClientException(USER_NOT_FOUND)).getMessage())
                .isEqualTo(RAW_MESSAGE);
    }

    @Test
    void remoteErrorIsIncludedIfTurnedOn() {
        String expected = "{\"code\":\"REMOTE_CALL_FAILED\",\"message\":\"Internal Server Error\",\"remoteError\":{\"status\":404,\"body\":" + USER_NOT_FOUND + "}}";
        WebApplicationContextRunner include = contextRunner.withPropertyValues(INCLUDE);
        assertJson(include, restClientException(USER_NOT_FOUND), 500, expected);
        assertJson(include, webClientException(USER_NOT_FOUND), 500, expected);
        assertJson(include, new IllegalStateException("Could not create the invoice", restClientException(USER_NOT_FOUND)), 500,
                   expected.replace("REMOTE_CALL_FAILED", "ILLEGAL_STATE"));
        assertJson(include.withPropertyValues("error.handling.response.field-names.remote-error=remote"), restClientException(USER_NOT_FOUND), 500,
                   expected.replace("remoteError", "remote"));
        assertJson(include, new ResourceAccessException("I/O error"), 500, "{\"code\":\"REMOTE_CALL_FAILED\",\"message\":\"Internal Server Error\"}");
    }

    @Test
    void bodiesThatAreNotJsonAreText() {
        WebApplicationContextRunner include = contextRunner.withPropertyValues(INCLUDE);
        assertThat(remoteErrorOf(include, "<h1>down</h1>")).containsEntry("body", "<h1>down</h1>");
        assertThat(remoteErrorOf(include, "404 not found")).containsEntry("body", "404 not found");
        assertThat(remoteErrorOf(include, "null")).containsEntry("body", "null");
        assertThat(remoteErrorOf(include, "")).containsOnlyKeys("status");
        assertThat(remoteErrorOf(include, "[\"" + "x".repeat(10_000) + "\"]").get("body"))
                .asString().startsWith("[\"xxx").hasSizeLessThan(10_100);
    }

    @Test
    void customizerCanRemoveTheRemoteError() {
        assertThat(handle(contextRunner.withPropertyValues(INCLUDE)
                                       .withBean(ApiErrorResponseCustomizer.class, () -> (response, context) -> response.removeProperty("remoteError")),
                          restClientException(USER_NOT_FOUND)).getProperties()).isEmpty();
    }

    @Test
    void remoteErrorCustomizerCanUseTheResponseOfTheOtherService() {
        WebApplicationContextRunner customized = contextRunner.withBean(RemoteErrorCustomizer.class, () -> (response, remoteError) ->
                remoteError.errorResponse()
                           .filter(error -> error.getCode().equals("USER_NOT_FOUND"))
                           .ifPresent(error -> response.httpStatus(remoteError.httpStatus()).code("CUSTOMER_NOT_FOUND").message(error.getMessage())));
        String expected = "{\"code\":\"CUSTOMER_NOT_FOUND\",\"message\":\"Could not find user 123\"}";
        assertJson(customized, restClientException(USER_NOT_FOUND), 404, expected);
        assertJson(customized, webClientException(USER_NOT_FOUND), 404, expected);

        String unchanged = "{\"code\":\"REMOTE_CALL_FAILED\",\"message\":\"Internal Server Error\"}";
        for (String body : List.of("{\"code\":\"OTHER\"}", "{\"error\":\"x\"}", "[1]", "<h1>down</h1>", "")) {
            assertJson(customized, restClientException(body), 500, unchanged);
        }
        assertJson(customized, new ResourceAccessException("I/O error"), 500, unchanged);
    }

    @Test
    void messageStaysNeutralIfTheCustomizerOnlySetsTheStatus() {
        assertJson(contextRunner.withBean(RemoteErrorCustomizer.class, () -> (response, remoteError) -> response.httpStatus(HttpStatus.NOT_FOUND)),
                   restClientException(USER_NOT_FOUND), 404, "{\"code\":\"REMOTE_CALL_FAILED\",\"message\":\"" + NEUTRAL_MESSAGE + "\"}");
    }

    @Test
    void errorResponseHasTheErrorsAndTheRealStatus() {
        String errors = "\"fieldErrors\":[{\"code\":\"REQUIRED_NOT_BLANK\",\"message\":\"must not be blank\",\"property\":\"name\",\"rejectedValue\":\"\",\"path\":\"name\"}]";
        ApiErrorResponse response = errorResponse("application/json", "{\"status\":\"wrong\",\"code\":\"VALIDATION_FAILED\",\"message\":\"Failed\"," + errors + "}");
        assertThat(response.getHttpStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getFieldErrors()).singleElement().satisfies(error -> assertThat(error.getProperty()).isEqualTo("name"));

        ApiErrorResponse problem = errorResponse("application/problem+json",
                                                 "{\"type\":\"validation-failed\",\"title\":\"Bad Request\",\"status\":400,\"detail\":\"Failed\",\"code\":\"VALIDATION_FAILED\",\"extra\":1," + errors + "}");
        assertThat(problem.getCode()).isEqualTo("VALIDATION_FAILED");
        assertThat(problem.getMessage()).isEqualTo("Failed");
        assertThat(problem.getProperties()).containsOnlyKeys("extra");
        assertThat(problem.getFieldErrors()).hasSize(1);
    }

    @Test
    void bodyOfAServiceWithoutThisLibraryCanBeRead() {
        WebApplicationContextRunner customized = contextRunner.withBean(RemoteErrorCustomizer.class, () -> (response, remoteError) ->
                response.code(remoteError.bodyAs(OtherError.class).map(OtherError::reason).orElse("NOTHING")));
        assertThat(handle(customized, restClientException("{\"reason\":\"NO_STOCK\",\"id\":1}")).getCode()).isEqualTo("NO_STOCK");
        assertThat(handle(customized, restClientException("<h1>down</h1>")).getCode()).isEqualTo("NOTHING");
        assertThat(handle(customized, restClientException("")).getCode()).isEqualTo("NOTHING");
    }

    @Test
    void failingCustomizerGivesTheDefaultResponse() {
        assertJson(contextRunner.withBean(RemoteErrorCustomizer.class, () -> (response, remoteError) -> {
            response.code("HALFWAY");
            throw new IllegalStateException("Failed");
        }), restClientException(USER_NOT_FOUND), 500, "{\"code\":\"REMOTE_CALL_FAILED\",\"message\":\"Internal Server Error\"}");
    }

    private static List<Exception> failedCalls() {
        return List.of(restClientException(USER_NOT_FOUND), webClientException(USER_NOT_FOUND), new ResourceAccessException("I/O error"));
    }

    private static RestClientResponseException restClientException(String body) {
        return restClientException("application/json", body);
    }

    private static RestClientResponseException restClientException(String contentType, String body) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.CONTENT_TYPE, contentType);
        return HttpClientErrorException.create(RAW_MESSAGE, HttpStatus.NOT_FOUND, "", headers, body.getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8);
    }

    private static WebClientResponseException webClientException(String body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return WebClientResponseException.create(404, "Not Found", headers, body.getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8);
    }

    private ApiErrorResponse errorResponse(String contentType, String body) {
        List<ApiErrorResponse> result = new ArrayList<>();
        handle(contextRunner.withBean(RemoteErrorCustomizer.class, () -> (response, remoteError) -> remoteError.errorResponse().ifPresent(result::add)),
               restClientException(contentType, body));
        assertThat(result).hasSize(1);
        return result.get(0);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> remoteErrorOf(WebApplicationContextRunner runner, String body) {
        return (Map<String, Object>) Objects.requireNonNull(handle(runner, restClientException(body)).getProperties().get("remoteError"));
    }

    private static ApiErrorResponse handle(WebApplicationContextRunner runner, Exception exception) {
        List<ApiErrorResponse> result = new ArrayList<>();
        runner.run(context -> result.add(context.getBean(ErrorHandlingFacade.class).handle(contextOf(exception))));
        assertThat(result).hasSize(1);
        return result.get(0);
    }

    private static void assertJson(WebApplicationContextRunner runner, Exception exception, int status, String json) {
        runner.run(context -> {
            ApiErrorResponse response = context.getBean(ErrorHandlingFacade.class).handle(contextOf(exception));
            assertThat(response.getHttpStatus().value()).isEqualTo(status);
            assertThat(context.getBean(ObjectMapper.class).writeValueAsString(response)).isEqualTo(json);
        });
    }

    record OtherError(String reason) {
    }

    @ResponseStatus(HttpStatus.NOT_FOUND)
    static class PaymentNotFoundException extends HttpClientErrorException {
        PaymentNotFoundException() {
            super(HttpStatus.NOT_FOUND, "No such payment");
        }
    }
}
