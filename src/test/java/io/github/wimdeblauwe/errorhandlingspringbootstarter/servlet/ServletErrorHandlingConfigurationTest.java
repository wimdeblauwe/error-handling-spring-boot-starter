package io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.*;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.HttpResponseStatusFromExceptionMapper;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.ConversionNotSupportedException;
import org.springframework.beans.TypeMismatchException;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.core.MethodParameter;
import org.springframework.core.annotation.AliasFor;
import org.springframework.core.annotation.Order;
import org.springframework.http.*;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.csrf.MissingCsrfTokenException;
import org.springframework.validation.method.MethodValidationResult;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.reflect.Method;
import java.util.*;
import java.util.stream.Stream;

import static io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorContexts.contextOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

/**
 * Uses only the auto-configuration, like an application does. Tests that scan the package of the library also
 * find classes that the auto-configuration forgets to register.
 */
@ExtendWith(OutputCaptureExtension.class)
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

    private static final String[] ALL_FIELD_NAMES = {
            "error.handling.response.include-status=true",
            "error.handling.response.field-names.code=error_code",
            "error.handling.response.field-names.message=error_message",
            "error.handling.response.field-names.status=http_status",
            "error.handling.response.field-names.field-errors=field_errors",
            "error.handling.response.field-names.global-errors=global_errors",
            "error.handling.response.field-names.parameter-errors=parameter_errors",
            "error.handling.response.field-names.property=property_name",
            "error.handling.response.field-names.rejected-value=rejected_value",
            "error.handling.response.field-names.path=property_path",
            "error.handling.response.field-names.parameter=parameter_name"};

    @Test
    void allFieldNamesCanBeChanged() {
        ApiErrorResponse response = ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED").message("Failed")
                                                    .fieldError(new ApiFieldError("INVALID_SIZE", "name", "too short", "a", "user.name"))
                                                    .globalError(new ApiGlobalError("INVALID_USER", "invalid user"))
                                                    .parameterError(new ApiParameterError("TOO_LARGE", "size", "too large", 200))
                                                    .build();
        contextRunner.withPropertyValues(ALL_FIELD_NAMES).run(context -> {
            ObjectMapper objectMapper = context.getBean(ObjectMapper.class);

            String json = objectMapper.writeValueAsString(response);

            assertThat(json).isEqualTo("{\"http_status\":400,\"error_code\":\"VALIDATION_FAILED\",\"error_message\":\"Failed\","
                                               + "\"field_errors\":[{\"error_code\":\"INVALID_SIZE\",\"error_message\":\"too short\",\"property_name\":\"name\",\"rejected_value\":\"a\",\"property_path\":\"user.name\"}],"
                                               + "\"global_errors\":[{\"error_code\":\"INVALID_USER\",\"error_message\":\"invalid user\"}],"
                                               + "\"parameter_errors\":[{\"error_code\":\"TOO_LARGE\",\"error_message\":\"too large\",\"parameter_name\":\"size\",\"rejected_value\":200}]}");
            ApiErrorResponse parsed = objectMapper.readValue(json, ApiErrorResponse.class);
            assertThat(parsed.getHttpStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
            assertThat(parsed.getProperties()).isEmpty();
            assertThat(objectMapper.writeValueAsString(parsed)).isEqualTo(json);
        });
    }

    @Test
    void changedFieldNamesAreUsedInProblemDetail() {
        ApiErrorResponse response = ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED")
                                                    .parameterError(new ApiParameterError("TOO_LARGE", "size", "too large", 200))
                                                    .build();
        contextRunner.withPropertyValues("error.handling.response.field-names.parameter=parameter_name")
                     .run(context -> {
                         ProblemDetail problemDetail = context.getBean(ProblemDetailFactory.class).build(response);

                         assertThat(problemDetail.getProperties()).containsEntry("parameterErrors", List.of(
                                 Map.of("code", "TOO_LARGE", "message", "too large", "parameter_name", "size", "rejectedValue", 200)));
                     });
    }

    @Test
    void changedFieldNamesAreUsedForTypeMismatches() {
        contextRunner.withPropertyValues(ALL_FIELD_NAMES)
                     .run(context -> assertThat(context.getBean(ErrorHandlingFacade.class)
                                                       .handle(contextOf(new TypeMismatchException("abc", Integer.class)))
                                                       .getProperties()).containsOnlyKeys("property_name", "rejected_value", "expectedType"));
    }

    @Test
    void rejectedValuesCanBeLeftOut() {
        ApiErrorResponse response = ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED")
                                                    .fieldError(new ApiFieldError("INVALID_SIZE", "password", "too short", "secret", "password"))
                                                    .parameterError(new ApiParameterError("INVALID_SIZE", "token", "too short", "secret"))
                                                    .build();
        contextRunner.run(context -> assertThat(context.getBean(ObjectMapper.class).writeValueAsString(response)).contains("secret"));
        contextRunner.withPropertyValues("error.handling.response.include-rejected-value=false")
                     .run(context -> {
                         ObjectMapper objectMapper = context.getBean(ObjectMapper.class);
                         String standard = objectMapper.writeValueAsString(response);
                         String problemDetail = objectMapper.writeValueAsString(context.getBean(ProblemDetailFactory.class).build(response));

                         assertThat(List.of(standard, problemDetail)).allSatisfy(json -> assertThat(json)
                                 .contains("\"property\":\"password\"", "\"parameter\":\"token\"")
                                 .doesNotContain("rejectedValue", "secret"));
                         assertThat(objectMapper.readValue(standard, ApiErrorResponse.class).getFieldErrors())
                                 .singleElement().satisfies(error -> assertThat(error.getRejectedValue()).isNull());
                         assertThat(context.getBean(ErrorHandlingFacade.class)
                                           .handle(contextOf(new TypeMismatchException("abc", Integer.class)))
                                           .getProperties()).containsOnlyKeys("property", "expectedType");
                     });
    }

    @ParameterizedTest
    @MethodSource("exceptionsWithDefaultHttpStatus")
    void httpStatusFromPropertiesIsUsed(Exception exception, HttpStatus defaultHttpStatus) {
        contextRunner.run(context -> assertThat(context.getBean(ErrorHandlingFacade.class).handle(contextOf(exception)).getHttpStatus())
                .isEqualTo(defaultHttpStatus));

        contextRunner.withPropertyValues("error.handling.http-statuses[" + exception.getClass().getName() + "]=I_AM_A_TEAPOT")
                     .run(context -> assertThat(context.getBean(ErrorHandlingFacade.class).handle(contextOf(exception)).getHttpStatus())
                             .isEqualTo(HttpStatus.I_AM_A_TEAPOT));
    }

    static Stream<Arguments> exceptionsWithDefaultHttpStatus() throws NoSuchMethodException {
        return Stream.of(
                Arguments.of(new ConstraintViolationException(Set.of()), HttpStatus.BAD_REQUEST),
                Arguments.of(handlerMethodValidationException(0), HttpStatus.BAD_REQUEST),
                Arguments.of(handlerMethodValidationException(-1), HttpStatus.INTERNAL_SERVER_ERROR),
                Arguments.of(new MissingServletRequestParameterException("name", "String"), HttpStatus.BAD_REQUEST),
                Arguments.of(new TypeMismatchException("abc", Integer.class), HttpStatus.BAD_REQUEST),
                Arguments.of(new ConversionNotSupportedException("abc", Integer.class, null), HttpStatus.INTERNAL_SERVER_ERROR),
                Arguments.of(new HttpRequestMethodNotSupportedException("POST", List.of("GET")), HttpStatus.METHOD_NOT_ALLOWED),
                Arguments.of(new HttpMediaTypeNotSupportedException("Not supported"), HttpStatus.UNSUPPORTED_MEDIA_TYPE),
                Arguments.of(new NoResourceFoundException(HttpMethod.GET, "/unknown", "unknown"), HttpStatus.NOT_FOUND),
                Arguments.of(new MaxUploadSizeExceededException(100), HttpStatus.CONTENT_TOO_LARGE),
                Arguments.of(new ErrorResponseException(HttpStatus.CONFLICT), HttpStatus.CONFLICT),
                Arguments.of(new ResponseStatusException(HttpStatus.GONE), HttpStatus.GONE),
                Arguments.of(new BadCredentialsException("test"), HttpStatus.UNAUTHORIZED),
                Arguments.of(new LockedException("test"), HttpStatus.UNAUTHORIZED),
                Arguments.of(new UserBlockedException("test"), HttpStatus.UNAUTHORIZED),
                Arguments.of(new InternalAuthenticationServiceException("test"), HttpStatus.INTERNAL_SERVER_ERROR),
                Arguments.of(new AccessDeniedException("test"), HttpStatus.FORBIDDEN),
                Arguments.of(new MissingCsrfTokenException("test"), HttpStatus.FORBIDDEN));
    }

    @Test
    void errorsOfAnInvalidReturnValueAreNotInTheResponse() {
        contextRunner.run(context -> {
            ErrorHandlingFacade facade = context.getBean(ErrorHandlingFacade.class);

            assertThat(facade.handle(contextOf(handlerMethodValidationException(0))).getGlobalErrors()).hasSize(1);
            assertThat(facade.handle(contextOf(handlerMethodValidationException(-1))).getGlobalErrors()).isEmpty();
        });
    }

    @Test
    void propertiesReplaceTheBuiltInCodeAndMessage() throws NoSuchMethodException {
        Exception exception = handlerMethodValidationException(0);
        contextRunner.run(context -> assertCodeAndMessage(context, exception, "VALIDATION_FAILED", "There was a validation failure."));

        String name = exception.getClass().getName();
        contextRunner.withPropertyValues("error.handling.codes[" + name + "]=INVALID", "error.handling.messages[" + name + "]=Not valid")
                     .run(context -> assertCodeAndMessage(context, exception, "INVALID", "Not valid"));
    }

    @Test
    void builtInCodeAndMessageAreMoreSpecificThanTheConfigurationOfASuperclass() throws NoSuchMethodException {
        Exception exception = handlerMethodValidationException(0);
        contextRunner.withPropertyValues("error.handling.match-superclasses=true",
                                         "error.handling.codes[java.lang.Exception]=GENERIC",
                                         "error.handling.messages[java.lang.Exception]=Something went wrong")
                     .run(context -> assertCodeAndMessage(context, exception, "VALIDATION_FAILED", "There was a validation failure."));
    }

    private static void assertCodeAndMessage(ApplicationContext context, Exception exception, String code, String message) {
        assertCode(context, exception, code);
        assertThat(context.getBean(ErrorHandlingFacade.class).handle(contextOf(exception)).getMessage()).isEqualTo(message);
    }

    private static void assertCode(ApplicationContext context, Exception exception, String code) {
        ApiErrorResponse response = context.getBean(ErrorHandlingFacade.class).handle(contextOf(exception));
        assertThat(response.getCode()).isEqualTo(code);
    }

    @Test
    void settingsAndAnnotationsAlsoApplyToSubclasses() {
        String[] settings = {"error.handling.http-statuses[java.lang.IllegalArgumentException]=I_AM_A_TEAPOT",
                "error.handling.codes[java.lang.IllegalArgumentException]=CONFIGURED",
                "error.handling.messages[java.lang.IllegalArgumentException]=Configured message"};
        contextRunner.withPropertyValues(settings)
                     .run(context -> {
                         assertCodeAndMessage(context, new NumberFormatException("Not a number"), "CONFIGURED", "Configured message");
                         assertHttpStatus(context, new NumberFormatException(), HttpStatus.I_AM_A_TEAPOT);
                         assertCode(context, new CarNotFoundException(), "NOT_FOUND_CODE");
                         assertHttpStatus(context, new CarNotFoundException(), HttpStatus.NOT_FOUND);
                     });
        contextRunner.withPropertyValues(settings)
                     .withPropertyValues("error.handling.match-superclasses=false")
                     .run(context -> {
                         assertCode(context, new NumberFormatException(), "NUMBER_FORMAT");
                         assertHttpStatus(context, new NumberFormatException(), HttpStatus.INTERNAL_SERVER_ERROR);
                         assertCode(context, new CarNotFoundException(), "CAR_NOT_FOUND");
                         assertHttpStatus(context, new CarNotFoundException(), HttpStatus.INTERNAL_SERVER_ERROR);
                     });
    }

    private static void assertHttpStatus(ApplicationContext context, Exception exception, HttpStatus httpStatus) {
        assertThat(context.getBean(ErrorHandlingFacade.class).handle(contextOf(exception)).getHttpStatus()).isEqualTo(httpStatus);
    }

    @Test
    void statusMapperOfTheApplicationWinsOverTheStatusInTheException() {
        contextRunner.withBean(HttpResponseStatusFromExceptionMapper.class, () -> new HttpResponseStatusFromExceptionMapper() {
                         @Override
                         public boolean canExtractResponseStatus(Throwable exception) {
                             return exception instanceof ResponseStatusException;
                         }

                         @Override
                         public HttpStatusCode getResponseStatus(Throwable exception) {
                             return HttpStatus.I_AM_A_TEAPOT;
                         }
                     })
                     .run(context -> assertHttpStatus(context, new ResponseStatusException(HttpStatus.GONE), HttpStatus.I_AM_A_TEAPOT));
    }

    @Test
    void failingStatusMapperIsSkipped() {
        contextRunner.withBean(HttpResponseStatusFromExceptionMapper.class, () -> new HttpResponseStatusFromExceptionMapper() {
                         @Override
                         public boolean canExtractResponseStatus(Throwable exception) {
                             return true;
                         }

                         @Override
                         public HttpStatusCode getResponseStatus(Throwable exception) {
                             return HttpStatusCode.valueOf(0);
                         }
                     })
                     .run(context -> {
                         assertHttpStatus(context, new IllegalStateException(), HttpStatus.INTERNAL_SERVER_ERROR);
                         assertHttpStatus(context, new ResponseStatusException(HttpStatus.GONE), HttpStatus.GONE);
                     });
    }

    @Test
    void statusOfAFailedRestClientCallIsNotCopied() {
        HttpClientErrorException exception = HttpClientErrorException.create(HttpStatus.UNAUTHORIZED, "Unauthorized", HttpHeaders.EMPTY, new byte[0], null);
        contextRunner.run(context -> assertHttpStatus(context, exception, HttpStatus.INTERNAL_SERVER_ERROR));
        contextRunner.withPropertyValues("error.handling.http-statuses[" + RestClientResponseException.class.getName() + "]=BAD_GATEWAY")
                     .run(context -> assertHttpStatus(context, exception, HttpStatus.BAD_GATEWAY));
        contextRunner.withBean(RemoteErrorCustomizer.class, () -> (response, remoteError) -> response.httpStatus(remoteError.httpStatus()))
                     .run(context -> assertHttpStatus(context, exception, HttpStatus.UNAUTHORIZED));
    }

    @Test
    void composedResponseStatusAnnotationIsUsed() {
        contextRunner.run(context -> assertHttpStatus(context, new ComposedAnnotationException(), HttpStatus.PAYMENT_REQUIRED));
    }

    @Retention(RetentionPolicy.RUNTIME)
    @ResponseStatus
    @interface ErrorStatus {
        @AliasFor(annotation = ResponseStatus.class, attribute = "code")
        HttpStatus status();
    }

    @ErrorStatus(status = HttpStatus.PAYMENT_REQUIRED)
    static class ComposedAnnotationException extends RuntimeException {
    }

    @Test
    void generatedCodesAreReadable() {
        contextRunner.run(context -> {
            assertCode(context, new SQLGrammarException(), "SQL_GRAMMAR");
            assertCode(context, new OAuth2LoginException(), "OAUTH2_LOGIN");
            assertCode(context, new Http404Exception(), "HTTP404");
            assertCode(context, new IOException(), "IO");
            assertCode(context, new Exception(), "EXCEPTION");
            assertCode(context, new IllegalStateException() {
            }, "ILLEGAL_STATE");
        });
        contextRunner.withPropertyValues("error.handling.default-code-strategy=fully-qualified-name")
                     .run(context -> assertCode(context, new IllegalStateException() {
                     }, "java.lang.IllegalStateException"));
    }

    static class SQLGrammarException extends RuntimeException {
    }

    static class OAuth2LoginException extends RuntimeException {
    }

    static class Http404Exception extends RuntimeException {
    }

    @Test
    void problemDetailTypeHasTheSameWordsAsTheCode() {
        Map.of("SQL_GRAMMAR", "sql-grammar",
               "OAUTH2_LOGIN", "oauth2-login",
               "OAuth2Login", "oauth2-login",
               "SQLGrammar", "sql-grammar",
               "HTTP2ERROR", "http2error",
               "my code", "my-code")
           .forEach((code, type) -> contextRunner.run(context -> assertThat(
                   context.getBean(ProblemDetailFactory.class).build(ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, code).build()).getType())
                   .hasToString(type)));
    }

    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ResponseErrorCode("NOT_FOUND_CODE")
    static class NotFoundException extends RuntimeException {
    }

    static class CarNotFoundException extends NotFoundException {
    }

    @Test
    void builtInCodesOnlyApplyToTheExactClass() {
        contextRunner.run(context -> {
            assertCode(context, new AccessDeniedException("test"), "ACCESS_DENIED");
            assertCode(context, new AuthorizationDeniedException("test"), "AUTHORIZATION_DENIED");
            assertCode(context, new MissingCsrfTokenException("test"), "MISSING_CSRF_TOKEN");
        });
        contextRunner.withPropertyValues("error.handling.codes[org.springframework.security.access.AccessDeniedException]=NO_ACCESS")
                     .run(context -> assertCode(context, new AuthorizationDeniedException("test"), "NO_ACCESS"));
    }

    @Test
    void responseErrorPropertyWorksForOwnSecurityExceptions() {
        contextRunner.run(context -> assertThat(context.getBean(ErrorHandlingFacade.class)
                                                       .handle(contextOf(new UserBlockedException("spam")))
                                                       .getProperties()).containsExactly(entry("reason", "spam")));
    }

    static class UserBlockedException extends AuthenticationException {
        @ResponseErrorProperty
        private final String reason;

        UserBlockedException(String reason) {
            super("User is blocked");
            this.reason = reason;
        }
    }

    /**
     * @param parameterIndex the index of the invalid parameter, or -1 for an invalid return value
     */
    private static HandlerMethodValidationException handlerMethodValidationException(int parameterIndex) throws NoSuchMethodException {
        Method method = String.class.getMethod("concat", String.class);
        ParameterValidationResult result = new ParameterValidationResult(
                new MethodParameter(method, parameterIndex), "",
                List.of(new DefaultMessageSourceResolvable(new String[]{"NotBlank"}, "must not be blank")),
                null, null, null, (error, sourceType) -> new Object());
        return new HandlerMethodValidationException(MethodValidationResult.create("", method, List.of(result)));
    }

    @Test
    void failingCustomizerDoesNotHideTheOriginalException(CapturedOutput output) {
        contextRunner.withBean("failingCustomizer", ApiErrorResponseCustomizer.class, () -> (response, context) -> {
                         response.message("Half finished").property("halfFinished", true);
                         throw new IllegalStateException("Error in customizer");
                     })
                     .withBean("workingCustomizer", ApiErrorResponseCustomizer.class, () -> (response, context) -> response.property("extra", "value"))
                     .run(context -> {
                         ApiErrorResponse response = context.getBean(ErrorHandlingFacade.class).handle(contextOf(new RuntimeException("Original error")));

                         assertThat(response.getMessage()).isEqualTo("Internal Server Error");
                         assertThat(response.getProperties()).containsExactly(entry("extra", "value"));
                         assertThat(output).contains("Error in customizer", "Original error");
                     });
    }

    @Test
    void allLoggingServiceFiltersAreUsed(CapturedOutput output) {
        contextRunner.withBean("noIllegalState", LoggingServiceFilter.class, () -> (response, exception) -> !(exception instanceof IllegalStateException))
                     .withBean("noNotFound", LoggingServiceFilter.class, () -> (response, exception) -> response.getHttpStatus() != HttpStatus.NOT_FOUND)
                     .run(context -> {
                         ErrorHandlingFacade facade = context.getBean(ErrorHandlingFacade.class);
                         facade.handle(contextOf(new IllegalStateException("Stopped by the first filter")));
                         facade.handle(contextOf(new ResponseStatusException(HttpStatus.NOT_FOUND, "Stopped by the second filter")));
                         facade.handle(contextOf(new RuntimeException("Not stopped")));

                         assertThat(output).contains("Not stopped")
                                           .doesNotContain("Stopped by the first filter", "Stopped by the second filter");
                     });
    }

    @Test
    void failingLoggingServiceFilterHasNoEffect(CapturedOutput output) {
        contextRunner.withBean(LoggingServiceFilter.class, () -> (response, exception) -> {
                         throw new IllegalStateException("Error in filter");
                     })
                     .run(context -> {
                         ApiErrorResponse response = context.getBean(ErrorHandlingFacade.class).handle(contextOf(new RuntimeException("Original error")));

                         assertThat(response.getMessage()).isEqualTo("Internal Server Error");
                         assertThat(output).contains("Error in filter", "Original error");
                     });
    }

    @Test
    void checkedExceptionFromCustomizerDoesNotHideTheOriginalException(CapturedOutput output) {
        contextRunner.withBean(ApiErrorResponseCustomizer.class, () -> (response, context) -> throwUnchecked(new IOException("Error in customizer")))
                     .run(context -> {
                         ApiErrorResponse response = context.getBean(ErrorHandlingFacade.class).handle(contextOf(new RuntimeException("Original error")));

                         assertThat(response.getMessage()).isEqualTo("Internal Server Error");
                         assertThat(output).contains("Error in customizer", "Original error");
                     });
    }

    /**
     * Throws a checked exception without declaring it, as all Kotlin code can do.
     */
    @SuppressWarnings("unchecked")
    private static <T extends Throwable> void throwUnchecked(Throwable exception) throws T {
        throw (T) exception;
    }

    @Test
    void customizersRunInOrder() {
        contextRunner.withUserConfiguration(OrderedCustomizers.class)
                     .run(context -> assertThat(context.getBean(ErrorHandlingFacade.class).handle(contextOf(new RuntimeException("Error"))).getMessage())
                             .isEqualTo("Internal Server Error, first, second"));
    }

    @Configuration
    static class OrderedCustomizers {
        @Bean
        @Order(2)
        ApiErrorResponseCustomizer second() {
            return (response, context) -> response.message(response.message() + ", second");
        }

        @Bean
        @Order(1)
        ApiErrorResponseCustomizer first() {
            return (response, context) -> response.message(response.message() + ", first");
        }
    }

    @Test
    void customizerCanChangeEverything() {
        contextRunner.withBean(ApiErrorResponseCustomizer.class, () -> (response, context) -> response
                             .httpStatus(HttpStatus.BAD_GATEWAY)
                             .code("CHANGED_" + response.code())
                             .message(context.exception().getMessage() + " on " + context.path()))
                     .run(context -> {
                         ApiErrorResponse response = context.getBean(ErrorHandlingFacade.class).handle(contextOf(new RuntimeException("Error")));

                         assertThat(response.getHttpStatus()).isEqualTo(HttpStatus.BAD_GATEWAY);
                         assertThat(response.getCode()).isEqualTo("CHANGED_RUNTIME");
                         assertThat(response.getMessage()).isEqualTo("Error on /test");
                     });
    }

    @Test
    void failingHandlerGivesTheDefaultResponse(CapturedOutput output) {
        List<Throwable> reports = new ArrayList<>();
        RuntimeException exception = new RuntimeException("Original error");
        contextRunner.withBean("failingHandler", ApiExceptionHandler.class, () -> new HandlerWithoutOrder("NOT_USED") {
                         @Override
                         public ApiErrorResponse handle(ErrorContext context) {
                             throwUnchecked(new IOException("Error in handler"));
                             return super.handle(context);
                         }
                     })
                     .withBean("nextHandler", ApiExceptionHandler.class, () -> new HandlerWithoutOrder("NEXT_HANDLER"))
                     .withBean(ExceptionReporter.class, () -> (context, response) -> reports.add(context.exception()))
                     .run(context -> {
                         ApiErrorResponse response = context.getBean(ErrorHandlingFacade.class).handle(contextOf(exception));

                         assertThat(response.getHttpStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
                         assertThat(response.getCode()).isEqualTo("RUNTIME");
                         assertThat(response.getMessage()).isEqualTo("Internal Server Error");
                         assertThat(output).contains("Error in handler", "Original error");
                         assertThat(reports).containsExactly(exception);
                     });
    }

    @Test
    void nextHandlerIsUsedWhenCanHandleFails(CapturedOutput output) {
        contextRunner.withBean("failingHandler", ApiExceptionHandler.class, () -> new HandlerWithoutOrder("NOT_USED") {
                         @Override
                         public boolean canHandle(ErrorContext context) {
                             throw new IllegalStateException("Error in canHandle");
                         }
                     })
                     .withBean("nextHandler", ApiExceptionHandler.class, () -> new HandlerWithoutOrder("NEXT_HANDLER"))
                     .run(context -> {
                         ApiErrorResponse response = context.getBean(ErrorHandlingFacade.class).handle(contextOf(new RuntimeException("Original error")));

                         assertThat(response.getCode()).isEqualTo("NEXT_HANDLER");
                         assertThat(output).contains("Error in canHandle", "Original error");
                     });
    }

    @Test
    void handlersRunInOrder() {
        contextRunner.withUserConfiguration(OrderedHandlers.class)
                     .run(context -> assertThat(context.getBean(ErrorHandlingFacade.class).handle(contextOf(new RuntimeException("Error"))).getCode())
                             .isEqualTo("ORDER_ON_BEAN_METHOD"));
    }

    @Configuration
    static class OrderedHandlers {
        @Bean
        ApiExceptionHandler orderOnClass() {
            return new HandlerWithOrder();
        }

        @Bean
        @Order(1)
        ApiExceptionHandler orderOnBeanMethod() {
            return new HandlerWithoutOrder("ORDER_ON_BEAN_METHOD");
        }
    }

    @Order(2)
    static class HandlerWithOrder extends HandlerWithoutOrder {
        HandlerWithOrder() {
            super("ORDER_ON_CLASS");
        }
    }

    static class HandlerWithoutOrder implements ApiExceptionHandler {
        private final String code;

        HandlerWithoutOrder(String code) {
            this.code = code;
        }

        @Override
        public boolean canHandle(ErrorContext context) {
            return true;
        }

        @Override
        public ApiErrorResponse handle(ErrorContext context) {
            return ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, code).build();
        }
    }

    @Test
    void handlerReceivesTheRequestOfAControllerException() {
        ContextRecorder recorder = new ContextRecorder();
        RuntimeException exception = new RuntimeException("Error in controller");
        MockHttpServletRequest request = new MockHttpServletRequest("PUT", "/app/users/a%20b");
        contextRunner.withBean(ContextRecorder.class, () -> recorder)
                     .run(context -> context.getBean(ErrorHandlingControllerAdvice.class)
                                            .handleException(exception, new ServletWebRequest(request), Locale.FRENCH));

        assertThat(recorder.contexts).singleElement().satisfies(context -> {
            assertThat(context.exception()).isSameAs(exception);
            assertThat(context.method()).isEqualTo(HttpMethod.PUT);
            assertThat(context.path()).isEqualTo("/app/users/a%20b");
            assertThat(context.locale()).isEqualTo(Locale.FRENCH);
        });
    }

    @Test
    void handlerReceivesTheRequestOfAFilterException() {
        ContextRecorder recorder = new ContextRecorder();
        RuntimeException exception = new RuntimeException("Error in filter");
        MockHttpServletRequest request = new MockHttpServletRequest("DELETE", "/users/42");
        request.addPreferredLocale(Locale.GERMAN);
        contextRunner.withPropertyValues("error.handling.servlet.handle-filter-exceptions=true")
                     .withBean(ContextRecorder.class, () -> recorder)
                     .run(context -> context.getBean(FilterChainExceptionHandlerFilter.class)
                                            .doFilter(request, new MockHttpServletResponse(), (req, res) -> {
                                                throw exception;
                                            }));

        assertThat(recorder.contexts).singleElement().satisfies(context -> {
            assertThat(context.exception()).isSameAs(exception);
            assertThat(context.method()).isEqualTo(HttpMethod.DELETE);
            assertThat(context.path()).isEqualTo("/users/42");
            assertThat(context.locale()).isEqualTo(Locale.GERMAN);
        });
    }

    /**
     * Remembers the contexts that it receives, and leaves the handling to the other handlers.
     */
    static class ContextRecorder implements ApiExceptionHandler {
        private final List<ErrorContext> contexts = new ArrayList<>();

        @Override
        public boolean canHandle(ErrorContext context) {
            contexts.add(context);
            return false;
        }

        @Override
        public ApiErrorResponse handle(ErrorContext context) {
            throw new UnsupportedOperationException();
        }
    }
}
