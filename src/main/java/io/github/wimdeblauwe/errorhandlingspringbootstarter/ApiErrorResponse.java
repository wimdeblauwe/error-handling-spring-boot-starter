package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;

import java.util.*;

/**
 * The response for a client, which will be serialized to JSON. It is immutable: use {@link #toBuilder()} to create a
 * changed copy.
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public final class ApiErrorResponse {
    private final HttpStatusCode httpStatus;
    private final HttpHeaders headers;
    private final String code;
    @Nullable
    private final String message;
    private final Map<String, @Nullable Object> properties;
    private final List<ApiFieldError> fieldErrors;
    private final List<ApiGlobalError> globalErrors;
    private final List<ApiParameterError> parameterErrors;

    private ApiErrorResponse(Builder builder) {
        this.httpStatus = builder.httpStatus;
        this.headers = builder.headers();
        this.code = builder.code;
        this.message = builder.message;
        this.properties = builder.properties();
        this.fieldErrors = builder.fieldErrors();
        this.globalErrors = builder.globalErrors();
        this.parameterErrors = builder.parameterErrors();
    }

    public static Builder builder(HttpStatusCode httpStatus, String code) {
        return new Builder(httpStatus, code);
    }

    /**
     * Creates a builder that contains everything of this response.
     */
    public Builder toBuilder() {
        return new Builder(httpStatus, code)
                .headers(headers)
                .message(message)
                .properties(properties)
                .fieldErrors(fieldErrors)
                .globalErrors(globalErrors)
                .parameterErrors(parameterErrors);
    }

    @JsonIgnore
    public HttpStatusCode getHttpStatus() {
        return httpStatus;
    }

    /**
     * The headers of the response, such as <code>Allow</code> or <code>Retry-After</code>. They can't be changed.
     */
    @JsonIgnore
    public HttpHeaders getHeaders() {
        return headers;
    }

    public String getCode() {
        return code;
    }

    @Nullable
    public String getMessage() {
        return message;
    }

    /**
     * The extra properties, in the order they were added. The map can't be changed.
     */
    @JsonAnyGetter
    public Map<String, @Nullable Object> getProperties() {
        return properties;
    }

    /**
     * The field errors. The list can't be changed.
     */
    public List<ApiFieldError> getFieldErrors() {
        return fieldErrors;
    }

    /**
     * The global errors. The list can't be changed.
     */
    public List<ApiGlobalError> getGlobalErrors() {
        return globalErrors;
    }

    /**
     * The parameter errors. The list can't be changed.
     */
    public List<ApiParameterError> getParameterErrors() {
        return parameterErrors;
    }

    /**
     * Builds an {@link ApiErrorResponse}. The methods without a parameter return the current values. Those are copies,
     * so changing them has no effect on the builder.
     */
    public static final class Builder {
        private HttpStatusCode httpStatus;
        private final HttpHeaders headers = new HttpHeaders();
        private String code;
        @Nullable
        private String message;
        private boolean originalMessage;
        private final Map<String, @Nullable Object> properties = new LinkedHashMap<>();
        private final List<ApiFieldError> fieldErrors = new ArrayList<>();
        private final List<ApiGlobalError> globalErrors = new ArrayList<>();
        private final List<ApiParameterError> parameterErrors = new ArrayList<>();

        private Builder(HttpStatusCode httpStatus, String code) {
            this.httpStatus = Objects.requireNonNull(httpStatus, "httpStatus");
            this.code = Objects.requireNonNull(code, "code");
        }

        public HttpStatusCode httpStatus() {
            return httpStatus;
        }

        public Builder httpStatus(HttpStatusCode httpStatus) {
            this.httpStatus = Objects.requireNonNull(httpStatus, "httpStatus");
            return this;
        }

        public HttpHeaders headers() {
            return HttpHeaders.readOnlyHttpHeaders(HttpHeaders.copyOf(headers));
        }

        /**
         * Replaces all headers. Use {@link #header(String, String...)} to set one.
         */
        public Builder headers(HttpHeaders headers) {
            HttpHeaders copy = HttpHeaders.copyOf(headers);
            this.headers.clear();
            this.headers.putAll(copy);
            return this;
        }

        /**
         * Sets a header of the response, such as <code>Retry-After</code>. It replaces the header if there already is one
         * with this name.
         */
        public Builder header(String name, String... values) {
            this.headers.put(name, List.of(values));
            return this;
        }

        public String code() {
            return code;
        }

        public Builder code(String code) {
            this.code = Objects.requireNonNull(code, "code");
            return this;
        }

        @Nullable
        public String message() {
            return message;
        }

        public Builder message(@Nullable String message) {
            this.message = message;
            this.originalMessage = false;
            return this;
        }

        /**
         * Sets the message, and remembers that nobody chose it.
         */
        Builder originalMessage(@Nullable String message) {
            this.message = message;
            this.originalMessage = true;
            return this;
        }

        /**
         * Whether the message is still the one of {@link #originalMessage(String)}.
         */
        boolean hasOriginalMessage() {
            return originalMessage;
        }

        public Map<String, @Nullable Object> properties() {
            return Collections.unmodifiableMap(new LinkedHashMap<>(properties));
        }

        /**
         * Replaces all extra properties. Use {@link #property(String, Object)} to add one.
         */
        public Builder properties(Map<String, @Nullable Object> properties) {
            Map<String, @Nullable Object> copy = new LinkedHashMap<>(properties);
            this.properties.clear();
            this.properties.putAll(copy);
            return this;
        }

        /**
         * Adds an extra property, or replaces the value if there already is an extra property with this name. An extra
         * property with the name of a standard field, such as <code>message</code>, replaces that field in the JSON.
         */
        public Builder property(String name, @Nullable Object value) {
            this.properties.put(Objects.requireNonNull(name, "name"), value);
            return this;
        }

        /**
         * Removes an extra property. Nothing happens if there is no such property.
         */
        public Builder removeProperty(String name) {
            this.properties.remove(name);
            return this;
        }

        public List<ApiFieldError> fieldErrors() {
            return List.copyOf(fieldErrors);
        }

        /**
         * Replaces all field errors. Use {@link #fieldError(ApiFieldError)} to add one.
         */
        public Builder fieldErrors(List<ApiFieldError> fieldErrors) {
            replaceAll(this.fieldErrors, fieldErrors);
            return this;
        }

        /**
         * Adds a field error.
         */
        public Builder fieldError(ApiFieldError fieldError) {
            this.fieldErrors.add(Objects.requireNonNull(fieldError, "fieldError"));
            return this;
        }

        public List<ApiGlobalError> globalErrors() {
            return List.copyOf(globalErrors);
        }

        /**
         * Replaces all global errors. Use {@link #globalError(ApiGlobalError)} to add one.
         */
        public Builder globalErrors(List<ApiGlobalError> globalErrors) {
            replaceAll(this.globalErrors, globalErrors);
            return this;
        }

        /**
         * Adds a global error.
         */
        public Builder globalError(ApiGlobalError globalError) {
            this.globalErrors.add(Objects.requireNonNull(globalError, "globalError"));
            return this;
        }

        public List<ApiParameterError> parameterErrors() {
            return List.copyOf(parameterErrors);
        }

        /**
         * Replaces all parameter errors. Use {@link #parameterError(ApiParameterError)} to add one.
         */
        public Builder parameterErrors(List<ApiParameterError> parameterErrors) {
            replaceAll(this.parameterErrors, parameterErrors);
            return this;
        }

        /**
         * Adds a parameter error.
         */
        public Builder parameterError(ApiParameterError parameterError) {
            this.parameterErrors.add(Objects.requireNonNull(parameterError, "parameterError"));
            return this;
        }

        public ApiErrorResponse build() {
            return new ApiErrorResponse(this);
        }

        private static <T> void replaceAll(List<T> target, List<T> replacement) {
            List<T> copy = List.copyOf(replacement);
            target.clear();
            target.addAll(copy);
        }
    }
}
