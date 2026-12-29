package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SuppressWarnings("NullAway")
@ExtendWith(OutputCaptureExtension.class)
class ProblemDetailFactoryTest {

    private final ErrorHandlingProperties properties = new ErrorHandlingProperties();
    private final ProblemDetailFactory factory = new ProblemDetailFactory(properties);
    private ApiErrorResponse errorResponse;

    @BeforeEach
    void setUp() {
        errorResponse = ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED").message("Validation failed")
                                        .fieldError(new ApiFieldError("INVALID_SIZE", "name", "too short", null, "user.name"))
                                        .globalError(new ApiGlobalError("INVALID_USER", "invalid user"))
                                        .parameterError(new ApiParameterError("REQUIRED_NOT_NULL", "id", "must not be null", null))
                                        .build();
    }

    @Test
    void allErrorsAreIncluded() {
        assertThat(factory.build(errorResponse).getProperties())
                .containsEntry("fieldErrors", errorResponse.getFieldErrors())
                .containsEntry("globalErrors", errorResponse.getGlobalErrors())
                .containsEntry("parameterErrors", errorResponse.getParameterErrors());
    }

    @Test
    void jsonFieldNamesAreUsed() {
        ErrorHandlingProperties.FieldNames fieldNames = properties.getResponse().getFieldNames();
        fieldNames.setCode("errorCode");
        fieldNames.setMessage("description");
        fieldNames.setFieldErrors("fieldFailures");
        fieldNames.setGlobalErrors("globalFailures");
        fieldNames.setParameterErrors("parameterFailures");

        Map<String, Object> result = factory.build(errorResponse).getProperties();

        assertThat(result).containsOnlyKeys("errorCode", "fieldFailures", "globalFailures", "parameterFailures")
                          .containsEntry("errorCode", "VALIDATION_FAILED");
        assertThat(asMaps(result.get("fieldFailures"))).singleElement().satisfies(error -> assertThat(error)
                .containsOnlyKeys("errorCode", "description", "property", "rejectedValue", "path")
                .containsEntry("errorCode", "INVALID_SIZE")
                .containsEntry("path", "user.name"));
        assertThat(asMaps(result.get("globalFailures"))).containsExactly(Map.of("errorCode", "INVALID_USER", "description", "invalid user"));
        assertThat(asMaps(result.get("parameterFailures"))).singleElement().satisfies(error -> assertThat(error)
                .containsOnlyKeys("errorCode", "description", "parameter", "rejectedValue")
                .containsEntry("parameter", "id"));
    }

    @Test
    void pathIsLeftOutWhenDisabled() {
        properties.getResponse().setIncludePath(false);

        assertThat(asMaps(factory.build(errorResponse).getProperties().get("fieldErrors"))).singleElement()
                                                                                           .satisfies(error -> assertThat(error).containsOnlyKeys("code", "message", "property", "rejectedValue"));
    }

    @Test
    void codeIsIncluded() {
        assertThat(factory.build(errorResponse).getProperties()).containsEntry("code", "VALIDATION_FAILED");
    }

    @Test
    void codeIsLeftOutWhenItHasTheNameOfAProblemDetailField() {
        properties.getResponse().getFieldNames().setCode("type");

        assertThat(factory.build(errorResponse).getProperties()).doesNotContainKey("type");
    }

    @Test
    void nothingIsLogged(CapturedOutput output) {
        factory.build(errorResponse);

        assertThat(output.getAll()).isEmpty();
    }

    @Test
    void extraPropertiesOfErrorsAreIncluded() {
        ApiErrorResponse response = ApiErrorResponse.builder(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED")
                                                    .fieldError(new ApiFieldError("INVALID_SIZE", "name", "too short", null, "user.name").withProperty("min", 10))
                                                    .globalError(new ApiGlobalError("INVALID_USER", "invalid user").withProperty("message", "replaced"))
                                                    .parameterError(new ApiParameterError("REQUIRED_NOT_NULL", "id", "must not be null", null).withProperty("hint", null))
                                                    .build();

        Map<String, Object> result = factory.build(response).getProperties();

        assertThat(asMaps(result.get("fieldErrors"))).singleElement().satisfies(error -> assertThat(error)
                .containsOnlyKeys("code", "message", "property", "rejectedValue", "path", "min")
                .containsEntry("min", 10));
        assertThat(asMaps(result.get("globalErrors"))).containsExactly(Map.of("code", "INVALID_USER", "message", "replaced"));
        assertThat(asMaps(result.get("parameterErrors"))).singleElement().satisfies(error -> assertThat(error)
                .containsOnlyKeys("code", "message", "parameter", "rejectedValue", "hint"));
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> asMaps(Object value) {
        return (List<Map<String, Object>>) value;
    }
}
