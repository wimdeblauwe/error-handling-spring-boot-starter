package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.jspecify.annotations.Nullable;
import org.springframework.boot.jackson.JacksonComponent;
import org.springframework.boot.jackson.ObjectValueSerializer;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@JacksonComponent
public class ApiErrorResponseSerializer extends ObjectValueSerializer<ApiErrorResponse> {

    private final ErrorHandlingProperties properties;

    public ApiErrorResponseSerializer(ErrorHandlingProperties properties) {
        this.properties = properties;
    }

    @Override
    public void serializeObject(ApiErrorResponse errorResponse,
                                JsonGenerator jsonGenerator,
                                SerializationContext serializationContext) {
        // An extra property with the name of a standard field replaces that field, so no name is written twice
        Set<String> extraPropertyNames = errorResponse.getProperties().keySet();
        ErrorHandlingProperties.FieldNames fieldNames = properties.getResponse().getFieldNames();
        if (properties.getResponse().isIncludeStatus() && !extraPropertyNames.contains(fieldNames.getStatus())) {
            jsonGenerator.writeNumberProperty(fieldNames.getStatus(), errorResponse.getHttpStatus().value());
        }
        if (!extraPropertyNames.contains(fieldNames.getCode())) {
            jsonGenerator.writeStringProperty(fieldNames.getCode(), errorResponse.getCode());
        }
        if (errorResponse.getMessage() != null && !extraPropertyNames.contains(fieldNames.getMessage())) {
            jsonGenerator.writeStringProperty(fieldNames.getMessage(), errorResponse.getMessage());
        }

        List<ApiFieldError> fieldErrors = errorResponse.getFieldErrors();
        if (!fieldErrors.isEmpty() && !extraPropertyNames.contains(fieldNames.getFieldErrors())) {
            jsonGenerator.writeArrayPropertyStart(fieldNames.getFieldErrors());
            for (ApiFieldError fieldError : fieldErrors) {
                Map<String, @Nullable Object> json = standardFields(fieldError.getCode(), fieldError.getMessage());
                json.put(fieldNames.getProperty(), fieldError.getProperty());
                if (properties.getResponse().isIncludeRejectedValue()) {
                    json.put(fieldNames.getRejectedValue(), fieldError.getRejectedValue());
                }
                if (properties.getResponse().isIncludePath()) {
                    json.put(fieldNames.getPath(), fieldError.getPath());
                }
                writeError(jsonGenerator, json, fieldError.getProperties());
            }
            jsonGenerator.writeEndArray();
        }

        List<ApiGlobalError> globalErrors = errorResponse.getGlobalErrors();
        if (!globalErrors.isEmpty() && !extraPropertyNames.contains(fieldNames.getGlobalErrors())) {
            jsonGenerator.writeArrayPropertyStart(fieldNames.getGlobalErrors());
            for (ApiGlobalError globalError : globalErrors) {
                writeError(jsonGenerator, standardFields(globalError.getCode(), globalError.getMessage()), globalError.getProperties());
            }
            jsonGenerator.writeEndArray();
        }

        List<ApiParameterError> parameterErrors = errorResponse.getParameterErrors();
        if (!parameterErrors.isEmpty() && !extraPropertyNames.contains(fieldNames.getParameterErrors())) {
            jsonGenerator.writeArrayPropertyStart(fieldNames.getParameterErrors());
            for (ApiParameterError parameterError : parameterErrors) {
                Map<String, @Nullable Object> json = standardFields(parameterError.getCode(), parameterError.getMessage());
                json.put(fieldNames.getParameter(), parameterError.getParameter());
                if (properties.getResponse().isIncludeRejectedValue()) {
                    json.put(fieldNames.getRejectedValue(), parameterError.getRejectedValue());
                }
                writeError(jsonGenerator, json, parameterError.getProperties());
            }
            jsonGenerator.writeEndArray();
        }

        for (var errorProperty : errorResponse.getProperties().entrySet()) {
            jsonGenerator.writePOJOProperty(errorProperty.getKey(), errorProperty.getValue());
        }
    }

    private Map<String, @Nullable Object> standardFields(String code, @Nullable String message) {
        Map<String, @Nullable Object> result = new LinkedHashMap<>();
        ErrorHandlingProperties.FieldNames fieldNames = properties.getResponse().getFieldNames();
        result.put(fieldNames.getCode(), code);
        result.put(fieldNames.getMessage(), message);
        return result;
    }

    private static void writeError(JsonGenerator jsonGenerator, Map<String, @Nullable Object> json, Map<String, @Nullable Object> extraProperties) {
        // An extra property with the name of a standard field replaces that field, so no name is written twice
        json.putAll(extraProperties);
        jsonGenerator.writeStartObject();
        json.forEach(jsonGenerator::writePOJOProperty);
        jsonGenerator.writeEndObject();
    }
}
