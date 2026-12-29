package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.springframework.boot.jackson.JacksonComponent;
import org.springframework.boot.jackson.ObjectValueSerializer;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;

import java.util.List;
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
        if (properties.isHttpStatusInJsonResponse() && !extraPropertyNames.contains("status")) {
            jsonGenerator.writeNumberProperty("status", errorResponse.getHttpStatus().value());
        }
        ErrorHandlingProperties.JsonFieldNames fieldNames = properties.getJsonFieldNames();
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
                jsonGenerator.writeStartObject()
                             .writeStringProperty(fieldNames.getCode(), fieldError.getCode())
                             .writeStringProperty(fieldNames.getMessage(), fieldError.getMessage())
                             .writeStringProperty("property", fieldError.getProperty())
                             .writePOJOProperty("rejectedValue", fieldError.getRejectedValue());
                if (properties.isAddPathToError()) {
                    jsonGenerator.writeStringProperty("path", fieldError.getPath());
                }
                jsonGenerator.writeEndObject();
            }
            jsonGenerator.writeEndArray();
        }

        List<ApiGlobalError> globalErrors = errorResponse.getGlobalErrors();
        if (!globalErrors.isEmpty() && !extraPropertyNames.contains(fieldNames.getGlobalErrors())) {
            jsonGenerator.writeArrayPropertyStart(fieldNames.getGlobalErrors());
            for (ApiGlobalError globalError : globalErrors) {
                jsonGenerator.writeStartObject()
                             .writeStringProperty(fieldNames.getCode(), globalError.getCode())
                             .writeStringProperty(fieldNames.getMessage(), globalError.getMessage())
                             .writeEndObject();
            }
            jsonGenerator.writeEndArray();
        }

        List<ApiParameterError> parameterErrors = errorResponse.getParameterErrors();
        if (!parameterErrors.isEmpty() && !extraPropertyNames.contains(fieldNames.getParameterErrors())) {
            jsonGenerator.writeArrayPropertyStart(fieldNames.getParameterErrors());
            for (ApiParameterError parameterError : parameterErrors) {
                jsonGenerator.writeStartObject()
                             .writeStringProperty(fieldNames.getCode(), parameterError.getCode())
                             .writeStringProperty(fieldNames.getMessage(), parameterError.getMessage())
                             .writeStringProperty("parameter", parameterError.getParameter())
                             .writePOJOProperty("rejectedValue", parameterError.getRejectedValue())
                             .writeEndObject();
            }
            jsonGenerator.writeEndArray();
        }

        for (var errorProperty : errorResponse.getProperties().entrySet()) {
            jsonGenerator.writePOJOProperty(errorProperty.getKey(), errorProperty.getValue());
        }
    }
}
