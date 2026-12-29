package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.util.ClassUtils;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;
import java.util.Optional;

/**
 * Gets the response of the other service from the exception of a client.
 */
class RemoteErrorReader {
    private static final boolean WEB_CLIENT_PRESENT = ClassUtils.isPresent(
            "org.springframework.web.reactive.function.client.WebClientResponseException", RemoteErrorReader.class.getClassLoader());

    private final ErrorHandlingProperties properties;
    private final JsonMapper applicationMapper;
    /**
     * Does not depend on how the application configures Jackson.
     */
    private final JsonMapper errorMapper;

    RemoteErrorReader(ErrorHandlingProperties properties, ApiErrorResponseDeserializer deserializer, @Nullable JsonMapper applicationMapper) {
        this.properties = properties;
        this.errorMapper = JsonMapper.builder()
                                     .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                                     .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
                                     .addModule(new SimpleModule().addDeserializer(ApiErrorResponse.class, deserializer))
                                     .build();
        this.applicationMapper = applicationMapper != null ? applicationMapper : errorMapper;
    }

    /**
     * Returns what the other service returned. It is empty if the exception is something else, or if there was no response.
     */
    Optional<RemoteError> read(Throwable exception) {
        if (exception instanceof RestClientResponseException e) {
            HttpHeaders headers = e.getResponseHeaders();
            return Optional.of(new Response(e, e.getStatusCode(), headers != null ? headers : HttpHeaders.EMPTY, e.getResponseBodyAsString()));
        }
        return WEB_CLIENT_PRESENT ? WebClientErrors.read(this, exception) : Optional.empty();
    }

    /**
     * Returns the maps, lists and values of a JSON body, or else the text of the body.
     */
    Object toJsonValue(String body) {
        try {
            Object value = errorMapper.readValue(body, Object.class);
            return value != null ? value : body;
        } catch (JacksonException e) {
            return body;
        }
    }

    /**
     * Only loaded if WebFlux is on the classpath.
     */
    private static class WebClientErrors {
        static Optional<RemoteError> read(RemoteErrorReader reader, Throwable exception) {
            return exception instanceof WebClientResponseException e
                    ? Optional.of(reader.new Response(e, e.getStatusCode(), e.getHeaders(), e.getResponseBodyAsString()))
                    : Optional.empty();
        }
    }

    private class Response implements RemoteError {
        private final Throwable exception;
        private final HttpStatusCode httpStatus;
        private final HttpHeaders headers;
        private final String body;

        Response(Throwable exception, HttpStatusCode httpStatus, HttpHeaders headers, String body) {
            this.exception = exception;
            this.httpStatus = httpStatus;
            this.headers = headers;
            this.body = body;
        }

        @Override
        public Throwable exception() {
            return exception;
        }

        @Override
        public HttpStatusCode httpStatus() {
            return httpStatus;
        }

        @Override
        public HttpHeaders headers() {
            return headers;
        }

        @Override
        public String body() {
            return body;
        }

        @Override
        public Optional<ApiErrorResponse> errorResponse() {
            try {
                if (!(errorMapper.readTree(body) instanceof ObjectNode json)) {
                    return Optional.empty();
                }
                ErrorHandlingProperties.FieldNames fieldNames = properties.getResponse().getFieldNames();
                if (isProblemDetail()) {
                    JsonNode detail = json.get("detail");
                    json.remove(List.of("type", "title", "status", "detail", "instance"));
                    if (detail != null) {
                        json.set(fieldNames.getMessage(), detail);
                    }
                }
                // The status of the response itself is used, because the body doesn't always have it
                json.remove(fieldNames.getStatus());
                ApiErrorResponse response = errorMapper.treeToValue(json, ApiErrorResponse.class);
                return Optional.of(response.toBuilder().httpStatus(httpStatus).build());
            } catch (JacksonException e) {
                return Optional.empty();
            }
        }

        @Override
        public <T> Optional<T> bodyAs(Class<T> type) {
            if (body.isBlank()) {
                return Optional.empty();
            }
            try {
                return Optional.ofNullable(applicationMapper.readValue(body, type));
            } catch (JacksonException e) {
                return Optional.empty();
            }
        }

        private boolean isProblemDetail() {
            String contentType = headers.getFirst(HttpHeaders.CONTENT_TYPE);
            return contentType != null && contentType.startsWith(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        }
    }
}
