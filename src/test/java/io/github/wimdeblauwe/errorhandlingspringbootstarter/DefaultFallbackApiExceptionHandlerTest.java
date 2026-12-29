package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.exception.*;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorCodeMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorMessageMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.HttpStatusMapper;
import org.assertj.core.api.HamcrestCondition;
import org.assertj.core.util.Lists;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.MethodNotAllowedException;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorContexts.contextOf;
import static org.assertj.core.api.Assertions.assertThat;


class DefaultFallbackApiExceptionHandlerTest {

    @Nested
    class HttpStatusTests {
        @Test
        void defaultHttpStatus() {
            ErrorHandlingProperties properties = new ErrorHandlingProperties();
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            ApiErrorResponse response = handler.handle(contextOf(new MyEntityNotFoundException()));
            assertThat(response.getHttpStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        }

        @Test
        void overrideViaAnnotation() {
            ErrorHandlingProperties properties = new ErrorHandlingProperties();
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            ApiErrorResponse response = handler.handle(contextOf(new ExceptionWithBadRequestStatus()));
            assertThat(response.getHttpStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        }

        @Test
        void overrideViaProperties() {
            ErrorHandlingProperties properties = new ErrorHandlingProperties();
            MyEntityNotFoundException exception = new MyEntityNotFoundException();
            properties.getHttpStatuses().put(exception.getClass().getName(), HttpStatus.BAD_REQUEST);
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            ApiErrorResponse response = handler.handle(contextOf(exception));
            assertThat(response.getHttpStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
        }

        @Test
        void propertiesHavePrecedenceOnAnnotation() {
            ErrorHandlingProperties properties = new ErrorHandlingProperties();
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            ExceptionWithBadRequestStatus exception = new ExceptionWithBadRequestStatus();
            properties.getHttpStatuses().put(exception.getClass().getName(), HttpStatus.I_AM_A_TEAPOT);
            ApiErrorResponse response = handler.handle(contextOf(exception));
            assertThat(response.getHttpStatus()).isEqualTo(HttpStatus.I_AM_A_TEAPOT);
        }

        @Test
        void propertiesConfigurationInSuperClass() {
            ErrorHandlingProperties properties = new ErrorHandlingProperties();
            properties.setMatchSuperclasses(true);
            properties.getHttpStatuses().put(RuntimeException.class.getName(), HttpStatus.GONE);
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            MyEntityNotFoundException exception = new MyEntityNotFoundException();
            ApiErrorResponse response = handler.handle(contextOf(exception));
            assertThat(response.getHttpStatus()).isEqualTo(HttpStatus.GONE);
        }

        @Test
        void propertiesConfigurationInSuperClassIfSearchDisabled() {
            ErrorHandlingProperties properties = new ErrorHandlingProperties();
            properties.setMatchSuperclasses(false);
            properties.getHttpStatuses().put(RuntimeException.class.getName(), HttpStatus.ALREADY_REPORTED);
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            MyEntityNotFoundException exception = new MyEntityNotFoundException();
            ApiErrorResponse response = handler.handle(contextOf(exception));
            assertThat(response.getHttpStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        }

    }

    @Nested
    class CodeTests {
        @Test
        void codeUsesResponseErrorCodeAnnotation() {
            ErrorHandlingProperties properties = new ErrorHandlingProperties();
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            ApiErrorResponse response = handler.handle(contextOf(new ExceptionWithResponseErrorCode()));
            assertThat(response.getCode()).isEqualTo("MY_ERROR_CODE");
        }

        @Test
        void codeUsesDefaultWhenNoResponseErrorCodeAnnotation() {
            ErrorHandlingProperties properties = new ErrorHandlingProperties();
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            ApiErrorResponse response = handler.handle(contextOf(new MyEntityNotFoundException()));
            assertThat(response.getCode()).isEqualTo("MY_ENTITY_NOT_FOUND");
        }

        @Test
        void codeUsesAllCapsWhenConfigured() {
            ErrorHandlingProperties properties = new ErrorHandlingProperties();
            properties.setDefaultCodeStrategy(ErrorHandlingProperties.DefaultCodeStrategy.ALL_CAPS);
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            ApiErrorResponse response = handler.handle(contextOf(new MyEntityNotFoundException()));
            assertThat(response.getCode()).isEqualTo("MY_ENTITY_NOT_FOUND");
        }

        @Test
        void codeUsesOverrideAlways() {
            ErrorHandlingProperties properties = new ErrorHandlingProperties();
            properties.setDefaultCodeStrategy(ErrorHandlingProperties.DefaultCodeStrategy.ALL_CAPS);
            Map<String, String> codes = new HashMap<>();
            codes.put("io.github.wimdeblauwe.errorhandlingspringbootstarter.exception.MyEntityNotFoundException", "MY_CUSTOM_ERROR_CODE");
            properties.setCodes(codes);
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            ApiErrorResponse response = handler.handle(contextOf(new MyEntityNotFoundException()));
            assertThat(response.getCode()).isEqualTo("MY_CUSTOM_ERROR_CODE");
        }

        @Test
        void propertiesHavePrecedenceOnAnnotation() {
            ErrorHandlingProperties properties = new ErrorHandlingProperties();
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            ExceptionWithResponseErrorCode exception = new ExceptionWithResponseErrorCode();
            properties.getCodes().put(exception.getClass().getName(), "CODE_VIA_PROPERTIES");
            ApiErrorResponse response = handler.handle(contextOf(exception));
            assertThat(response.getCode()).isEqualTo("CODE_VIA_PROPERTIES");
        }

        @Test
        void propertiesConfigurationInSuperClass() {
            ErrorHandlingProperties properties = new ErrorHandlingProperties();
            properties.setMatchSuperclasses(true);
            properties.getCodes().put(RuntimeException.class.getName(), "RUNTIME");
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            MyEntityNotFoundException exception = new MyEntityNotFoundException();
            ApiErrorResponse response = handler.handle(contextOf(exception));
            assertThat(response.getCode()).isEqualTo("RUNTIME");
        }

        @Test
        void propertiesConfigurationInSuperClassIfSearchDisabled() {
            ErrorHandlingProperties properties = new ErrorHandlingProperties();
            properties.setMatchSuperclasses(false);
            properties.getCodes().put(RuntimeException.class.getName(), "RUNTIME");
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            MyEntityNotFoundException exception = new MyEntityNotFoundException();
            ApiErrorResponse response = handler.handle(contextOf(exception));
            assertThat(response.getCode()).isEqualTo("MY_ENTITY_NOT_FOUND");
        }
    }

    @Nested
    class MessageTests {
        @Test
        void messageUsesExceptionMessage() {
            ErrorHandlingProperties properties = createPropertiesThatShowTheMessage();
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            ApiErrorResponse response = handler.handle(contextOf(new RuntimeException("This is the exception message")));
            assertThat(response.getMessage()).isEqualTo("This is the exception message");
        }

        @Test
        void propertiesHavePrecedenceOnExceptionMessage() {
            ErrorHandlingProperties properties = createPropertiesThatShowTheMessage();
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            RuntimeException exception = new RuntimeException("This is the exception message");
            properties.getMessages().put(exception.getClass().getName(), "This is the exception message via properties");
            ApiErrorResponse response = handler.handle(contextOf(exception));
            assertThat(response.getMessage()).isEqualTo("This is the exception message via properties");
        }

        @Test
        void propertiesConfigurationInSuperClass() {
            ErrorHandlingProperties properties = createPropertiesThatShowTheMessage();
            properties.setMatchSuperclasses(true);
            properties.getMessages().put(RuntimeException.class.getName(), "A runtime exception happened");
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            MyEntityNotFoundException exception = new MyEntityNotFoundException();
            ApiErrorResponse response = handler.handle(contextOf(exception));
            assertThat(response.getMessage()).isEqualTo("A runtime exception happened");
        }

        @Test
        void propertiesConfigurationInSuperClassWithHierarchyReset() {
            ErrorHandlingProperties properties = createPropertiesThatShowTheMessage();
            properties.setMatchSuperclasses(true);
            properties.getMessages().put(RuntimeException.class.getName(), "A runtime exception happened");
            properties.getMessages().put(ApplicationException.class.getName(), null);
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            // class at hierarchy reset point
            ApplicationException applicationException = new ApplicationException("Application exception message");
            ApiErrorResponse applicationExceptionResponse = handler.handle(contextOf(applicationException));
            assertThat(applicationExceptionResponse.getMessage()).isEqualTo("Application exception message");
            // subclass within reset hierarchy
            SubclassOfApplicationException subclassOfApplicationException = new SubclassOfApplicationException("Subclass of application exception message");
            ApiErrorResponse subclassOfApplicationExceptionResponse = handler.handle(contextOf(subclassOfApplicationException));
            assertThat(subclassOfApplicationExceptionResponse.getMessage()).isEqualTo("Subclass of application exception message");
            // class outside reset hierarchy
            MyEntityNotFoundException exception = new MyEntityNotFoundException();
            ApiErrorResponse response = handler.handle(contextOf(exception));
            assertThat(response.getMessage()).isEqualTo("A runtime exception happened");
        }

        @Test
        void propertiesConfigurationInSuperClassIfSearchDisabled() {
            ErrorHandlingProperties properties = createPropertiesThatShowTheMessage();
            properties.setMatchSuperclasses(false);
            properties.getMessages().put(RuntimeException.class.getName(), "A runtime exception happened");
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            MyEntityNotFoundException exception = new MyEntityNotFoundException();
            ApiErrorResponse response = handler.handle(contextOf(exception));
            assertThat(response.getMessage()).isNull();
        }
    }

    @Nested
    class ResponseErrorPropertyOnFieldTests {
        @Test
        void testResponseErrorPropertyOnField() {
            ErrorHandlingProperties properties = createPropertiesThatShowTheMessage();
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            ApiErrorResponse response = handler.handle(contextOf(new ExceptionWithResponseErrorPropertyOnField("myValue")));
            assertThat(response.getHttpStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
            assertThat(response.getCode()).isEqualTo("EXCEPTION_WITH_RESPONSE_ERROR_PROPERTY_ON_FIELD");
            assertThat(response.getMessage()).isNull();
            assertThat(response.getProperties()).hasEntrySatisfying("myProperty", new HamcrestCondition<>(Matchers.is("myValue")));
        }

        @Test
        void testResponseErrorPropertyOnFieldWithMessage() {
            ErrorHandlingProperties properties = createPropertiesThatShowTheMessage();
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            ApiErrorResponse response = handler.handle(contextOf(new ExceptionWithResponseErrorPropertyOnField("This is an exceptional case.", "myValue")));
            assertThat(response.getHttpStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
            assertThat(response.getCode()).isEqualTo("EXCEPTION_WITH_RESPONSE_ERROR_PROPERTY_ON_FIELD");
            assertThat(response.getMessage()).isEqualTo("This is an exceptional case.");
            assertThat(response.getProperties()).hasEntrySatisfying("myProperty", new HamcrestCondition<>(Matchers.is("myValue")));
        }

        @Test
        void testResponseErrorPropertyOnFieldWithNullValue() {
            ErrorHandlingProperties properties = createPropertiesThatShowTheMessage();
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            ApiErrorResponse response = handler.handle(contextOf(new ExceptionWithResponseErrorPropertyOnField(null)));
            assertThat(response.getHttpStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
            assertThat(response.getCode()).isEqualTo("EXCEPTION_WITH_RESPONSE_ERROR_PROPERTY_ON_FIELD");
            assertThat(response.getMessage()).isNull();
            assertThat(response.getProperties()).doesNotContainKey("myProperty");
        }

        @Test
        void testResponseErrorPropertyOnFieldWithNullValueIncluded() {
            ErrorHandlingProperties properties = createPropertiesThatShowTheMessage();
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            ApiErrorResponse response = handler.handle(contextOf(new ExceptionWithResponseErrorPropertyOnFieldWithIncludeIfNull(null)));
            assertThat(response.getHttpStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
            assertThat(response.getCode()).isEqualTo("EXCEPTION_WITH_RESPONSE_ERROR_PROPERTY_ON_FIELD_WITH_INCLUDE_IF_NULL");
            assertThat(response.getMessage()).isNull();
            assertThat(response.getProperties()).hasEntrySatisfying("myProperty", new HamcrestCondition<>(Matchers.nullValue()));
        }

        @Test
        void testResponseErrorPropertyOnFieldOfSuperclass() {
            ErrorHandlingProperties properties = createPropertiesThatShowTheMessage();
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            ApiErrorResponse response = handler.handle(contextOf(new SubclassOfExceptionWithResponseErrorPropertyOnField("test message", "test property")));
            assertThat(response.getHttpStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
            assertThat(response.getCode()).isEqualTo("SUBCLASS_OF_EXCEPTION_WITH_RESPONSE_ERROR_PROPERTY_ON_FIELD");
            assertThat(response.getMessage()).isEqualTo("test message");
            assertThat(response.getProperties()).hasEntrySatisfying("myProperty", new HamcrestCondition<>(Matchers.is("test property")));
        }
    }

    @Nested
    class ResponseErrorPropertyOnMethodTests {
        @Test
        void testResponseErrorPropertyOnMethod() {
            ErrorHandlingProperties properties = createPropertiesThatShowTheMessage();
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            ApiErrorResponse response = handler.handle(contextOf(new ExceptionWithResponseErrorPropertyOnMethod("myValue")));
            assertThat(response.getHttpStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
            assertThat(response.getCode()).isEqualTo("EXCEPTION_WITH_RESPONSE_ERROR_PROPERTY_ON_METHOD");
            assertThat(response.getMessage()).isNull();
            assertThat(response.getProperties()).hasEntrySatisfying("myProperty", new HamcrestCondition<>(Matchers.is("myValue")));
        }

        @Test
        void testResponseErrorPropertyOnMethodWithMessage() {
            ErrorHandlingProperties properties = createPropertiesThatShowTheMessage();
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            ApiErrorResponse response = handler.handle(contextOf(new ExceptionWithResponseErrorPropertyOnMethod("This is an exceptional case.", "myValue")));
            assertThat(response.getHttpStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
            assertThat(response.getCode()).isEqualTo("EXCEPTION_WITH_RESPONSE_ERROR_PROPERTY_ON_METHOD");
            assertThat(response.getMessage()).isEqualTo("This is an exceptional case.");
            assertThat(response.getProperties()).hasEntrySatisfying("myProperty", new HamcrestCondition<>(Matchers.is("myValue")));
        }

        @Test
        void testResponseErrorPropertyOnMethodWithNullValue() {
            ErrorHandlingProperties properties = createPropertiesThatShowTheMessage();
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            ApiErrorResponse response = handler.handle(contextOf(new ExceptionWithResponseErrorPropertyOnMethod(null)));
            assertThat(response.getHttpStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
            assertThat(response.getCode()).isEqualTo("EXCEPTION_WITH_RESPONSE_ERROR_PROPERTY_ON_METHOD");
            assertThat(response.getMessage()).isNull();
            assertThat(response.getProperties()).doesNotContainKey("myProperty");
        }

        @Test
        void testResponseErrorPropertyOnMethodWithNullValueIncluded() {
            ErrorHandlingProperties properties = createPropertiesThatShowTheMessage();
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            ApiErrorResponse response = handler.handle(contextOf(new ExceptionWithResponseErrorPropertyOnMethodWithIncludeIfNull(null)));
            assertThat(response.getHttpStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
            assertThat(response.getCode()).isEqualTo("EXCEPTION_WITH_RESPONSE_ERROR_PROPERTY_ON_METHOD_WITH_INCLUDE_IF_NULL");
            assertThat(response.getMessage()).isNull();
            assertThat(response.getProperties()).hasEntrySatisfying("myProperty", new HamcrestCondition<>(Matchers.nullValue()));
        }

        @Test
        void testResponseErrorPropertyOnMethodOfSuperclass() {
            ErrorHandlingProperties properties = createPropertiesThatShowTheMessage();
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            ApiErrorResponse response = handler.handle(contextOf(new SubclassOfExceptionWithResponseErrorPropertyOnMethod("test message", "myValue")));
            assertThat(response.getHttpStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
            assertThat(response.getCode()).isEqualTo("SUBCLASS_OF_EXCEPTION_WITH_RESPONSE_ERROR_PROPERTY_ON_METHOD");
            assertThat(response.getMessage()).isEqualTo("test message");
            assertThat(response.getProperties()).hasEntrySatisfying("myProperty", new HamcrestCondition<>(Matchers.is("myValue")));
        }

        @Test
        void testResponseErrorPropertyOnMethodWithSetterOnlyPropertyPresent() {
            ErrorHandlingProperties properties = createPropertiesThatShowTheMessage();
            DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
            ApiErrorResponse response = handler.handle(contextOf(new ExceptionWithSetterOnlyProperty("myValue")));
            assertThat(response.getProperties()).hasEntrySatisfying("myProperty", new HamcrestCondition<>(Matchers.is("myValue")));
        }
    }

    static class ExceptionWithSetterOnlyProperty extends RuntimeException {
        private final String myProperty;

        ExceptionWithSetterOnlyProperty(String myProperty) {
            this.myProperty = myProperty;
        }

        @ResponseErrorProperty
        public String getMyProperty() {
            return myProperty;
        }

        // A write-only bean property: its PropertyDescriptor has no read method.
        // The name sorts before "myProperty", so it is visited first.
        public void setAWriteOnlyProperty(String value) {
        }
    }

    @Test
    void testResponseStatusForResponseStatusException() {
        ErrorHandlingProperties properties = createPropertiesThatShowTheMessage();
        DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
        ApiErrorResponse response = handler.handle(contextOf(new ResponseStatusException(HttpStatus.I_AM_A_TEAPOT, "Test of a response status exception message")));
        assertThat(response.getHttpStatus()).isEqualTo(HttpStatus.I_AM_A_TEAPOT);
        assertThat(response.getCode()).isEqualTo("RESPONSE_STATUS");
        assertThat(response.getMessage()).isEqualTo("418 I_AM_A_TEAPOT \"Test of a response status exception message\"");
    }

    @Test
    void testResponseStatusForMethodNotAllowedException() {
        ErrorHandlingProperties properties = createPropertiesThatShowTheMessage();
        DefaultFallbackApiExceptionHandler handler = createDefaultFallbackApiExceptionHandler(properties);
        ApiErrorResponse response = handler.handle(contextOf(new MethodNotAllowedException(HttpMethod.OPTIONS, Lists.newArrayList(HttpMethod.GET, HttpMethod.POST))));
        assertThat(response.getHttpStatus()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
        assertThat(response.getCode()).isEqualTo("METHOD_NOT_ALLOWED");
        assertThat(response.getMessage()).isEqualTo("405 METHOD_NOT_ALLOWED \"Request method 'OPTIONS' is not supported.\"");
    }

    private static ErrorHandlingProperties createPropertiesThatShowTheMessage() {
        ErrorHandlingProperties properties = new ErrorHandlingProperties();
        properties.getResponse().setIncludeMessage(ErrorHandlingProperties.IncludeMessage.ALWAYS);
        return properties;
    }

    private DefaultFallbackApiExceptionHandler createDefaultFallbackApiExceptionHandler(ErrorHandlingProperties properties) {
        return new DefaultFallbackApiExceptionHandler(new HttpStatusMapper(properties, List.of()),
                                                      new ErrorCodeMapper(properties),
                                                      new ErrorMessageMapper(properties));
    }

}
