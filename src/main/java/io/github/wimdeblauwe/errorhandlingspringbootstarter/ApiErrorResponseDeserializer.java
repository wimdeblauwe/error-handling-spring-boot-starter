package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingProperties.FieldNames;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.jackson.JacksonComponent;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.exc.MismatchedInputException;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * This deserializer should do the inverse of ApiErrorResponseSerializer. For example, we cannot assume the
 * status field is present because the serializer doesn't always include it. If it is absent, the
 * status defaults to {@link HttpStatus#INTERNAL_SERVER_ERROR}.
 * <p>
 * With v4.6.0 of the starter in Spring Boot v3.x, it's possible to fully deserialize an `ApiErrorResponse` like so:
 * <pre>
 * {@code
 * ApiErrorResponse errorResponse = objectMapper.readValue(jsonString, ApiErrorResponse.class);
 * }
 * </pre>
 * <p>
 * In the absence of this deserializer, in Spring Boot v4 the snippet above only deserializes the root properties of
 * ApiErrorResponse. Nested properties such as globalErrors and fieldErrors are not populated.
 * <p>
 * This starter restores the ability to fully deserialize an ApiErrorResponse in Spring Boot v4 via the snippet above.
 */
@JacksonComponent
public class ApiErrorResponseDeserializer extends ValueDeserializer<ApiErrorResponse> {

    private final FieldNames errorFieldNames;

    public ApiErrorResponseDeserializer(ErrorHandlingProperties errorHandlingProperties) {
        this.errorFieldNames = errorHandlingProperties.getResponse().getFieldNames();
    }

    @Override
    public ApiErrorResponse deserialize(JsonParser parser, DeserializationContext ctx) throws JacksonException {
        var codeFieldName = errorFieldNames.getCode();
        var messageFieldName = errorFieldNames.getMessage();
        var statusFieldName = errorFieldNames.getStatus();
        var propertyFieldName = errorFieldNames.getProperty();
        var rejectedValueFieldName = errorFieldNames.getRejectedValue();
        var pathFieldName = errorFieldNames.getPath();
        var parameterFieldName = errorFieldNames.getParameter();

        JsonNode jsonRoot = parser.readValueAsTree();
        var code = requiredString(jsonRoot, codeFieldName, ctx);
        var message = optionalString(jsonRoot, messageFieldName);
        JsonNode statusNode = jsonRoot.get(statusFieldName);
        HttpStatusCode httpStatus = statusNode != null && !statusNode.isNull() ?
                HttpStatusCode.valueOf(statusNode.asInt()) : HttpStatus.INTERNAL_SERVER_ERROR;
        var responseBuilder = ApiErrorResponse.builder(httpStatus, code).message(message);

        BiConsumer<String, Consumer<JsonNode>> deserializeArray = (propertyName, elementDeserializer) -> {
            if (jsonRoot.has(propertyName)) {
                jsonRoot.get(propertyName).forEach(elementDeserializer);
            }
        };

        // Converts the value of a JSON node to a String, Boolean, Number, List, null, etc.
        Function<@Nullable JsonNode, @Nullable Object> toNodeValue = node -> node == null ? null : ctx.readTreeAsValue(node, Object.class);

        deserializeArray.accept(errorFieldNames.getFieldErrors(), error -> {
            var errorCode = requiredString(error, codeFieldName, ctx);
            var errorMessage = optionalString(error, messageFieldName);
            var property = requiredString(error, propertyFieldName, ctx);
            var rejectedValue = toNodeValue.apply(error.get(rejectedValueFieldName));
            var path = optionalString(error, pathFieldName);
            var fieldError = new ApiFieldError(errorCode, property, errorMessage, rejectedValue, path);
            for (String name : extraPropertyNames(error, codeFieldName, messageFieldName, propertyFieldName, rejectedValueFieldName, pathFieldName)) {
                fieldError = fieldError.withProperty(name, toNodeValue.apply(error.get(name)));
            }
            responseBuilder.fieldError(fieldError);
        });

        deserializeArray.accept(errorFieldNames.getGlobalErrors(), error -> {
            var errorCode = requiredString(error, codeFieldName, ctx);
            var errorMessage = optionalString(error, messageFieldName);
            var globalError = new ApiGlobalError(errorCode, errorMessage);
            for (String name : extraPropertyNames(error, codeFieldName, messageFieldName)) {
                globalError = globalError.withProperty(name, toNodeValue.apply(error.get(name)));
            }
            responseBuilder.globalError(globalError);
        });

        deserializeArray.accept(errorFieldNames.getParameterErrors(), error -> {
            var errorCode = requiredString(error, codeFieldName, ctx);
            var errorMessage = optionalString(error, messageFieldName);
            var parameter = requiredString(error, parameterFieldName, ctx);
            var rejectedValue = toNodeValue.apply(error.get(rejectedValueFieldName));
            var parameterError = new ApiParameterError(errorCode, parameter, errorMessage, rejectedValue);
            for (String name : extraPropertyNames(error, codeFieldName, messageFieldName, parameterFieldName, rejectedValueFieldName)) {
                parameterError = parameterError.withProperty(name, toNodeValue.apply(error.get(name)));
            }
            responseBuilder.parameterError(parameterError);
        });

        // Any unknown root properties must be extra properties added to the response
        // https://wimdeblauwe.github.io/error-handling-spring-boot-starter/4.6.0/#adding-extra-properties-in-the-response
        extraPropertyNames(jsonRoot,
                           statusFieldName,
                           codeFieldName,
                           messageFieldName,
                           errorFieldNames.getFieldErrors(),
                           errorFieldNames.getGlobalErrors(),
                           errorFieldNames.getParameterErrors())
                .forEach(name -> responseBuilder.property(name, toNodeValue.apply(jsonRoot.get(name))));
        return responseBuilder.build();
    }

    private static List<String> extraPropertyNames(JsonNode node, String... standardNames) {
        List<String> standardNamesList = List.of(standardNames);
        return node.propertyNames().stream().filter(name -> !standardNamesList.contains(name)).toList();
    }

    /**
     * Returns the text of the given property, or {@code null} if the property is missing or is JSON {@code null}.
     * Jackson's {@code asString()} returns an empty string for JSON {@code null}, which would turn a {@code null}
     * message or path into {@code ""} after a round trip.
     */
    @Nullable
    private static String optionalString(JsonNode node, String propertyName) {
        JsonNode value = node.get(propertyName);
        return value == null || value.isNull() ? null : value.asString();
    }

    private static String requiredString(JsonNode node, String propertyName, DeserializationContext ctx) {
        String value = optionalString(node, propertyName);
        if (value == null) {
            throw MismatchedInputException.from(ctx.getParser(), ApiErrorResponse.class,
                                                "Missing required property '" + propertyName + "'");
        }
        return value;
    }
}
