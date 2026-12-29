package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.Map;

public class ApiFieldError {
    private final String code;
    private final String property;
    @Nullable
    private final String message;
    @Nullable
    private final Object rejectedValue;
    @Nullable
    private final String path;
    private final Map<String, @Nullable Object> properties;

    public ApiFieldError(String code, String property, @Nullable String message, @Nullable Object rejectedValue, @Nullable String path) {
        this(code, property, message, rejectedValue, path, Collections.emptyMap());
    }

    private ApiFieldError(String code, String property, @Nullable String message, @Nullable Object rejectedValue, @Nullable String path,
                          Map<String, @Nullable Object> properties) {
        this.code = code;
        this.property = property;
        this.message = message;
        this.rejectedValue = rejectedValue;
        this.path = path;
        this.properties = properties;
    }

    public String getCode() {
        return code;
    }

    public String getProperty() {
        return property;
    }

    @Nullable
    public String getMessage() {
        return message;
    }

    @Nullable
    public Object getRejectedValue() {
        return rejectedValue;
    }

    @Nullable
    public String getPath() {
        return path;
    }

    /**
     * The extra properties, in the order they were added. The map can't be changed.
     */
    @JsonAnyGetter
    public Map<String, @Nullable Object> getProperties() {
        return properties;
    }

    /**
     * Returns a copy of this error with an extra property, such as the minimum size of the field. An extra property
     * with the name of a standard field, such as <code>message</code>, replaces that field in the JSON.
     */
    public ApiFieldError withProperty(String name, @Nullable Object value) {
        return new ApiFieldError(code, property, message, rejectedValue, path, ExtraProperties.with(properties, name, value));
    }
}
