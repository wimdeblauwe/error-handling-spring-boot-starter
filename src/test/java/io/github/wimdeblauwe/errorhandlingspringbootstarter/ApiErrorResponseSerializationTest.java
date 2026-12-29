package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;
import org.springframework.boot.test.json.JsonContent;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.annotation.DirtiesContext;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

@JsonTest
@Import(ErrorHandlingProperties.class)
class ApiErrorResponseSerializationTest {

    @Autowired
    private JacksonTester<ApiErrorResponse> tester;
    @Autowired
    private ErrorHandlingProperties properties;

    @Test
    void testSerialization() throws IOException {
        JsonContent<ApiErrorResponse> content = tester.write(ApiErrorResponse.builder(HttpStatus.BAD_GATEWAY, "TEST_CODE").message("Test message").build());
        assertThat(content).extractingJsonPathStringValue("$.code").isEqualTo("TEST_CODE");
        assertThat(content).extractingJsonPathStringValue("$.message").isEqualTo("Test message");
        assertThat(content).doesNotHaveJsonPath("$.httpStatus");
    }

    @Test
    void testSerializationWithFieldError() throws IOException {
        ApiErrorResponse response = ApiErrorResponse.builder(HttpStatus.BAD_GATEWAY, "TEST_CODE").message("Test message")
                                                    .fieldError(new ApiFieldError("FIELD_ERROR_CODE", "testField", "Test Field Message", "bad", "path"))
                                                    .build();
        JsonContent<ApiErrorResponse> content = tester.write(response);
        assertThat(content).extractingJsonPathStringValue("$.code").isEqualTo("TEST_CODE");
        assertThat(content).extractingJsonPathStringValue("$.message").isEqualTo("Test message");
        assertThat(content).doesNotHaveJsonPath("$.httpStatus");
        assertThat(content).extractingJsonPathStringValue("$.fieldErrors[0].code").isEqualTo("FIELD_ERROR_CODE");
        assertThat(content).extractingJsonPathStringValue("$.fieldErrors[0].property").isEqualTo("testField");
        assertThat(content).extractingJsonPathStringValue("$.fieldErrors[0].message").isEqualTo("Test Field Message");
        assertThat(content).extractingJsonPathStringValue("$.fieldErrors[0].rejectedValue").isEqualTo("bad");
        assertThat(content).extractingJsonPathStringValue("$.fieldErrors[0].path").isEqualTo("path");
    }

    @Test
    void testSerializationWithFieldErrorWithNullRejectedValue() throws IOException {
        ApiErrorResponse response = ApiErrorResponse.builder(HttpStatus.BAD_GATEWAY, "TEST_CODE").message("Test message")
                                                    .fieldError(new ApiFieldError("FIELD_ERROR_CODE", "testField", "Test Field Message", null, "path"))
                                                    .build();
        JsonContent<ApiErrorResponse> content = tester.write(response);
        assertThat(content).extractingJsonPathStringValue("$.code").isEqualTo("TEST_CODE");
        assertThat(content).extractingJsonPathStringValue("$.message").isEqualTo("Test message");
        assertThat(content).doesNotHaveJsonPath("$.httpStatus");
        assertThat(content).extractingJsonPathStringValue("$.fieldErrors[0].code").isEqualTo("FIELD_ERROR_CODE");
        assertThat(content).extractingJsonPathStringValue("$.fieldErrors[0].property").isEqualTo("testField");
        assertThat(content).extractingJsonPathStringValue("$.fieldErrors[0].message").isEqualTo("Test Field Message");
        assertThat(content).extractingJsonPathValue("$.fieldErrors[0].rejectedValue").isNull();
        assertThat(content).extractingJsonPathStringValue("$.fieldErrors[0].path").isEqualTo("path");
    }

    @Test
    @DirtiesContext
    void testSerializationLeavesOutPathWhenDisabled() throws IOException {
        properties.getResponse().setIncludePath(false);
        ApiErrorResponse response = ApiErrorResponse.builder(HttpStatus.BAD_GATEWAY, "TEST_CODE").message("Test message")
                                                    .fieldError(new ApiFieldError("FIELD_ERROR_CODE", "testField", "Test Field Message", null, null))
                                                    .build();
        assertThat(tester.write(response).getJson()).doesNotContain("\"path\"");
    }

    @Test
    void testSerializationWithPropertyThatHasTheNameOfAStandardField() throws IOException {
        ApiErrorResponse response = ApiErrorResponse.builder(HttpStatus.BAD_GATEWAY, "TEST_CODE").message("Test message")
                                                    .property("message", "Message from property")
                                                    .build();
        assertThat(tester.write(response).getJson()).isEqualTo("{\"code\":\"TEST_CODE\",\"message\":\"Message from property\"}");
    }

    @Test
    void testSerializationLeavesOutMessageWhenThereIsNone() throws IOException {
        ApiErrorResponse response = ApiErrorResponse.builder(HttpStatus.BAD_GATEWAY, "TEST_CODE").message("Test message")
                                                    .message(null)
                                                    .build();
        assertThat(tester.write(response).getJson()).isEqualTo("{\"code\":\"TEST_CODE\"}");
    }

    @Test
    void testSerializationWithGlobalError() throws IOException {
        ApiErrorResponse response = ApiErrorResponse.builder(HttpStatus.BAD_GATEWAY, "TEST_CODE").message("Test message")
                                                    .globalError(new ApiGlobalError("GLOBAL_ERROR_CODE", "Test Global Message"))
                                                    .build();
        JsonContent<ApiErrorResponse> content = tester.write(response);
        assertThat(content).extractingJsonPathStringValue("$.code").isEqualTo("TEST_CODE");
        assertThat(content).extractingJsonPathStringValue("$.message").isEqualTo("Test message");
        assertThat(content).doesNotHaveJsonPath("$.httpStatus");
        assertThat(content).extractingJsonPathStringValue("$.globalErrors[0].code").isEqualTo("GLOBAL_ERROR_CODE");
        assertThat(content).extractingJsonPathStringValue("$.globalErrors[0].message").isEqualTo("Test Global Message");
    }

    @Test
    void testExtraPropertiesOfErrors() throws IOException {
        ApiErrorResponse response = ApiErrorResponse.builder(HttpStatus.BAD_GATEWAY, "TEST_CODE").message("Test message")
                                                    .fieldError(new ApiFieldError("INVALID_SIZE", "name", "size", "a", "user.name").withProperty("min", 10).withProperty("max", null))
                                                    .globalError(new ApiGlobalError("GLOBAL", "global").withProperty("message", "replaced"))
                                                    .parameterError(new ApiParameterError("TOO_LARGE", "size", "max", 200).withProperty("max", 100))
                                                    .build();

        String json = tester.write(response).getJson();

        assertThat(json).isEqualTo("{\"code\":\"TEST_CODE\",\"message\":\"Test message\","
                                           + "\"fieldErrors\":[{\"code\":\"INVALID_SIZE\",\"message\":\"size\",\"property\":\"name\",\"rejectedValue\":\"a\",\"path\":\"user.name\",\"min\":10,\"max\":null}],"
                                           + "\"globalErrors\":[{\"code\":\"GLOBAL\",\"message\":\"replaced\"}],"
                                           + "\"parameterErrors\":[{\"code\":\"TOO_LARGE\",\"message\":\"max\",\"parameter\":\"size\",\"rejectedValue\":200,\"max\":100}]}");
        ApiErrorResponse parsed = tester.parseObject(json);
        assertThat(parsed.getFieldErrors().get(0).getProperties()).containsExactly(entry("min", 10), entry("max", null));
        assertThat(parsed.getGlobalErrors().get(0).getProperties()).isEmpty();
        assertThat(parsed.getParameterErrors().get(0).getProperties()).containsExactly(entry("max", 100));
    }

    @Test
    void testSerializationWithErrorProperty() throws IOException {
        ApiErrorResponse response = ApiErrorResponse.builder(HttpStatus.BAD_GATEWAY, "TEST_CODE").message("Test message")
                                                    .property("property1", "stringValue")
                                                    .property("property2", 15)
                                                    .build();
        JsonContent<ApiErrorResponse> content = tester.write(response);
        assertThat(content).extractingJsonPathStringValue("$.code").isEqualTo("TEST_CODE");
        assertThat(content).extractingJsonPathStringValue("$.message").isEqualTo("Test message");
        assertThat(content).doesNotHaveJsonPath("$.httpStatus");
        assertThat(content).extractingJsonPathStringValue("$.property1").isEqualTo("stringValue");
        assertThat(content).extractingJsonPathNumberValue("$.property2").isEqualTo(15);
    }

    @Test
    void testSerializationWithErrorPropertyThatIsNull() throws IOException {
        ApiErrorResponse response = ApiErrorResponse.builder(HttpStatus.BAD_GATEWAY, "TEST_CODE").message("Test message")
                                                    .property("property1", null)
                                                    .build();
        JsonContent<ApiErrorResponse> content = tester.write(response);
        assertThat(content).extractingJsonPathStringValue("$.code").isEqualTo("TEST_CODE");
        assertThat(content).extractingJsonPathStringValue("$.message").isEqualTo("Test message");
        assertThat(content).doesNotHaveJsonPath("$.httpStatus");
        assertThat(content).extractingJsonPathValue("$.property1").isNull();
    }

    @Test
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.AFTER_METHOD)
    void testHttpStatusInJsonResponse() throws IOException {
        properties.getResponse().setIncludeStatus(true);
        ApiErrorResponse response = ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "TEST_CODE").message("Test message").build();

        JsonContent<ApiErrorResponse> content = tester.write(response);
        assertThat(content).extractingJsonPathNumberValue("$.status").isEqualTo(400);
    }

    @Test
    void testHttpStatusInJsonResponseDisabledByDefault() throws IOException {
        ApiErrorResponse response = ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "TEST_CODE").message("Test message").build();

        JsonContent<ApiErrorResponse> content = tester.write(response);
        assertThat(content).doesNotHaveJsonPath("$.status");
    }

    @Nested
    class CustomFieldNamesTests {
        @BeforeEach
        void setCustomName() {
            ErrorHandlingProperties.FieldNames fieldNames = properties.getResponse().getFieldNames();
            fieldNames.setMessage("description");
            fieldNames.setCode("errorCode");
            fieldNames.setFieldErrors("fieldFailures");
            fieldNames.setGlobalErrors("globalFailures");
        }

        @AfterEach
        void resetCustomName() {
            ErrorHandlingProperties.FieldNames fieldNames = properties.getResponse().getFieldNames();
            fieldNames.setMessage("message");
            fieldNames.setCode("code");
            fieldNames.setFieldErrors("fieldErrors");
            fieldNames.setGlobalErrors("globalErrors");
        }

        @Test
        void testSerializationWithCustomMessageFieldName() throws IOException {
            JsonContent<ApiErrorResponse> content = tester.write(ApiErrorResponse.builder(HttpStatus.BAD_GATEWAY, "TEST_CODE").message("Test message").build());
            assertThat(content).extractingJsonPathStringValue("$.errorCode").isEqualTo("TEST_CODE");
            assertThat(content).extractingJsonPathStringValue("$.description").isEqualTo("Test message");
            assertThat(content).doesNotHaveJsonPath("$.httpStatus");
        }

        @Test
        void testSerializationWithFieldError() throws IOException {
            ApiErrorResponse response = ApiErrorResponse.builder(HttpStatus.BAD_GATEWAY, "TEST_CODE").message("Test message")
                                                        .fieldError(new ApiFieldError("FIELD_ERROR_CODE", "testField", "Test Field Message", "bad", "path"))
                                                        .build();
            JsonContent<ApiErrorResponse> content = tester.write(response);
            assertThat(content).extractingJsonPathStringValue("$.errorCode").isEqualTo("TEST_CODE");
            assertThat(content).extractingJsonPathStringValue("$.description").isEqualTo("Test message");
            assertThat(content).doesNotHaveJsonPath("$.httpStatus");
            assertThat(content).extractingJsonPathStringValue("$.fieldFailures[0].errorCode").isEqualTo("FIELD_ERROR_CODE");
            assertThat(content).extractingJsonPathStringValue("$.fieldFailures[0].property").isEqualTo("testField");
            assertThat(content).extractingJsonPathStringValue("$.fieldFailures[0].description").isEqualTo("Test Field Message");
            assertThat(content).extractingJsonPathStringValue("$.fieldFailures[0].rejectedValue").isEqualTo("bad");
            assertThat(content).extractingJsonPathStringValue("$.fieldFailures[0].path").isEqualTo("path");
        }

        @Test
        void testSerializationWithGlobalError() throws IOException {
            ApiErrorResponse response = ApiErrorResponse.builder(HttpStatus.BAD_GATEWAY, "TEST_CODE").message("Test message")
                                                        .globalError(new ApiGlobalError("GLOBAL_ERROR_CODE", "Test Global Message"))
                                                        .build();
            JsonContent<ApiErrorResponse> content = tester.write(response);
            assertThat(content).extractingJsonPathStringValue("$.errorCode").isEqualTo("TEST_CODE");
            assertThat(content).extractingJsonPathStringValue("$.description").isEqualTo("Test message");
            assertThat(content).doesNotHaveJsonPath("$.httpStatus");
            assertThat(content).extractingJsonPathStringValue("$.globalFailures[0].errorCode").isEqualTo("GLOBAL_ERROR_CODE");
            assertThat(content).extractingJsonPathStringValue("$.globalFailures[0].description").isEqualTo("Test Global Message");
        }

    }
}
