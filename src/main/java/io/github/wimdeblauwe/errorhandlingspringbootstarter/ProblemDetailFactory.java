package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.jspecify.annotations.Nullable;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.*;
import java.util.function.Function;

@Component
public class ProblemDetailFactory {
    private static final Set<String> PROBLEM_DETAIL_FIELD_NAMES = Set.of("type", "title", "status", "detail", "instance");

    private final ErrorHandlingProperties properties;

    public ProblemDetailFactory(ErrorHandlingProperties properties) {
        this.properties = properties;
    }

    public ProblemDetail build(ApiErrorResponse errorResponse) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(errorResponse.getHttpStatus(), errorResponse.getMessage());
        problemDetail.setDetail(errorResponse.getMessage());
        try {
            problemDetail.setType(new URI(properties.getResponse().getProblemDetail().getTypePrefix() + toType(errorResponse.getCode())));
        } catch (URISyntaxException ignored) {
            // Ignore invalid URI
        }

        ErrorHandlingProperties.FieldNames fieldNames = properties.getResponse().getFieldNames();
        Map<String, @Nullable Object> allProperties = new LinkedHashMap<>();
        if (!PROBLEM_DETAIL_FIELD_NAMES.contains(fieldNames.getCode())) {
            allProperties.put(fieldNames.getCode(), errorResponse.getCode());
        }
        allProperties.putAll(errorResponse.getProperties());
        putErrors(allProperties, fieldNames.getFieldErrors(), errorResponse.getFieldErrors(), ApiFieldError::getProperties, this::toMap);
        putErrors(allProperties, fieldNames.getGlobalErrors(), errorResponse.getGlobalErrors(), ApiGlobalError::getProperties, this::toMap);
        putErrors(allProperties, fieldNames.getParameterErrors(), errorResponse.getParameterErrors(), ApiParameterError::getProperties, this::toMap);
        // setProperty() is used because setProperties() does not accept null values
        allProperties.forEach(problemDetail::setProperty);

        return problemDetail;
    }

    private <T> void putErrors(Map<String, @Nullable Object> target, String name, List<T> errors,
                               Function<T, Map<String, @Nullable Object>> getExtraProperties,
                               Function<T, Map<String, @Nullable Object>> toMap) {
        if (!errors.isEmpty()) {
            // Only use maps when needed: Jackson settings like a property naming strategy work on classes, not on maps.
            // Extra properties need a map, because one with the name of a standard field has to replace that field.
            boolean useMaps = !isDefaultErrorFormat()
                    || errors.stream().anyMatch(error -> !getExtraProperties.apply(error).isEmpty());
            target.put(name, useMaps ? errors.stream().map(toMap).toList() : errors);
        }
    }

    private boolean isDefaultErrorFormat() {
        ErrorHandlingProperties.FieldNames fieldNames = properties.getResponse().getFieldNames();
        return fieldNames.getCode().equals("code")
                && fieldNames.getMessage().equals("message")
                && fieldNames.getProperty().equals("property")
                && fieldNames.getRejectedValue().equals("rejectedValue")
                && fieldNames.getPath().equals("path")
                && fieldNames.getParameter().equals("parameter")
                && properties.getResponse().isIncludePath()
                && properties.getResponse().isIncludeRejectedValue();
    }

    private Map<String, @Nullable Object> toMap(ApiFieldError error) {
        Map<String, @Nullable Object> result = toMap(error.getCode(), error.getMessage());
        ErrorHandlingProperties.FieldNames fieldNames = properties.getResponse().getFieldNames();
        result.put(fieldNames.getProperty(), error.getProperty());
        if (properties.getResponse().isIncludeRejectedValue()) {
            result.put(fieldNames.getRejectedValue(), error.getRejectedValue());
        }
        if (properties.getResponse().isIncludePath()) {
            result.put(fieldNames.getPath(), error.getPath());
        }
        result.putAll(error.getProperties());
        return result;
    }

    private Map<String, @Nullable Object> toMap(ApiGlobalError error) {
        Map<String, @Nullable Object> result = toMap(error.getCode(), error.getMessage());
        result.putAll(error.getProperties());
        return result;
    }

    private Map<String, @Nullable Object> toMap(ApiParameterError error) {
        Map<String, @Nullable Object> result = toMap(error.getCode(), error.getMessage());
        ErrorHandlingProperties.FieldNames fieldNames = properties.getResponse().getFieldNames();
        result.put(fieldNames.getParameter(), error.getParameter());
        if (properties.getResponse().isIncludeRejectedValue()) {
            result.put(fieldNames.getRejectedValue(), error.getRejectedValue());
        }
        result.putAll(error.getProperties());
        return result;
    }

    private Map<String, @Nullable Object> toMap(String code, @Nullable String message) {
        Map<String, @Nullable Object> result = new LinkedHashMap<>();
        ErrorHandlingProperties.FieldNames fieldNames = properties.getResponse().getFieldNames();
        result.put(fieldNames.getCode(), code);
        result.put(fieldNames.getMessage(), message);
        return result;
    }

    private String toType(String input) {
        if (!properties.getResponse().getProblemDetail().isKebabCaseType()) {
            return input;
        }
        if (input.isEmpty()) {
            return input;
        }

        return input
                .replaceAll("([a-z])([A-Z])", "$1-$2")  // camelCase boundaries
                .replaceAll("([A-Z])([A-Z][a-z])", "$1-$2")  // handle acronyms
                .replaceAll("\\s+", "-")  // spaces to hyphens
                .replace("_", "-")  // underscores to hyphens
                .toLowerCase(Locale.ROOT);
    }
}
