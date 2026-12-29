package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

class ApiErrorResponseTest {
    private static final ApiFieldError FIELD_ERROR = new ApiFieldError("INVALID_SIZE", "name", "too short", "a", "user.name");
    private static final ApiGlobalError GLOBAL_ERROR = new ApiGlobalError("INVALID_USER", "invalid user");
    private static final ApiParameterError PARAMETER_ERROR = new ApiParameterError("REQUIRED_NOT_NULL", "id", "must not be null", null);

    @Test
    void toBuilderKeepsEverything() {
        ApiErrorResponse response = fullResponse().build();

        assertThat(response.toBuilder().build()).usingRecursiveComparison().isEqualTo(response);
        assertThat(response.getHttpStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getCode()).isEqualTo("USER_NOT_FOUND");
        assertThat(response.getMessage()).isEqualTo("Not found");
        assertThat(response.getHeaders().get("Allow")).containsExactly("GET", "POST");
        assertThat(response.getProperties()).containsExactly(entry("userId", 123));
        assertThat(response.getFieldErrors()).containsExactly(FIELD_ERROR);
        assertThat(response.getGlobalErrors()).containsExactly(GLOBAL_ERROR);
        assertThat(response.getParameterErrors()).containsExactly(PARAMETER_ERROR);
    }

    @Test
    void propertiesKeepTheOrderInWhichTheyWereAdded() {
        ApiErrorResponse response = ApiErrorResponse.builder(HttpStatus.NOT_FOUND, "CODE")
                                                    .property("z", 1)
                                                    .property("a", null)
                                                    .property("m", 3)
                                                    .property("b", 4)
                                                    .removeProperty("m")
                                                    .property("z", 5)
                                                    .build();

        assertThat(response.getProperties()).containsExactly(entry("z", 5), entry("a", null), entry("b", 4));
    }

    @Test
    void builderChangesDoNotReachTheResponse() {
        ApiErrorResponse.Builder builder = fullResponse();
        ApiErrorResponse response = builder.build();

        builder.message("Changed").header("Retry-After", "10").removeProperty("userId").fieldErrors(List.of()).globalErrors(List.of()).parameterErrors(List.of());

        assertThat(response).usingRecursiveComparison().isEqualTo(fullResponse().build());
    }

    @Test
    void replacingWithTheValuesOfTheBuilderItselfWorks() {
        ApiErrorResponse.Builder builder = fullResponse();

        builder.properties(builder.properties()).fieldErrors(builder.fieldErrors());

        assertThat(builder.build()).usingRecursiveComparison().isEqualTo(fullResponse().build());
    }

    @Test
    void responseIsReadOnly() {
        ApiErrorResponse response = fullResponse().build();
        Map<String, @Nullable Object> properties = response.getProperties();
        List<ApiFieldError> fieldErrors = response.getFieldErrors();

        assertThatExceptionOfType(UnsupportedOperationException.class).isThrownBy(() -> properties.put("extra", 1));
        assertThatExceptionOfType(UnsupportedOperationException.class).isThrownBy(fieldErrors::clear);
    }

    private static ApiErrorResponse.Builder fullResponse() {
        return ApiErrorResponse.builder(HttpStatus.NOT_FOUND, "USER_NOT_FOUND")
                               .message("Not found")
                               .header("Allow", "GET", "POST")
                               .property("userId", 123)
                               .fieldError(FIELD_ERROR)
                               .globalError(GLOBAL_ERROR)
                               .parameterError(PARAMETER_ERROR);
    }
}
