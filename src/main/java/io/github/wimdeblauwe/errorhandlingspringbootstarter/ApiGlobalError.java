package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.Map;

public class ApiGlobalError {
    private final String code;
    @Nullable
    private final String message;
    private final Map<String, @Nullable Object> properties;

    public ApiGlobalError(String code, @Nullable String message) {
        this(code, message, Collections.emptyMap());
    }

    private ApiGlobalError(String code, @Nullable String message, Map<String, @Nullable Object> properties) {
        this.code = code;
        this.message = message;
        this.properties = properties;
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
     * Returns a copy of this error with an extra property. An extra property with the name of a standard field, such
     * as <code>message</code>, replaces that field in the JSON.
     */
    public ApiGlobalError withProperty(String name, @Nullable Object value) {
        return new ApiGlobalError(code, message, ExtraProperties.with(properties, name, value));
    }
}
