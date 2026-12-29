package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.Map;

public class ApiParameterError {
    private final String code;
    private final String parameter;
    @Nullable
    private final String message;
    @Nullable
    private final Object rejectedValue;
    private final Map<String, @Nullable Object> properties;

    public ApiParameterError(String code, String parameter, @Nullable String message, @Nullable Object rejectedValue) {
        this(code, parameter, message, rejectedValue, Collections.emptyMap());
    }

    private ApiParameterError(String code, String parameter, @Nullable String message, @Nullable Object rejectedValue,
                              Map<String, @Nullable Object> properties) {
        this.code = code;
        this.parameter = parameter;
        this.message = message;
        this.rejectedValue = rejectedValue;
        this.properties = properties;
    }

    public String getCode() {
        return code;
    }

    public String getParameter() {
        return parameter;
    }

    @Nullable
    public String getMessage() {
        return message;
    }

    @Nullable
    public Object getRejectedValue() {
        return rejectedValue;
    }

    /**
     * The extra properties, in the order they were added. The map can't be changed.
     */
    @JsonAnyGetter
    public Map<String, @Nullable Object> getProperties() {
        return properties;
    }

    /**
     * Returns a copy of this error with an extra property, such as the maximum value of the parameter. An extra
     * property with the name of a standard field, such as <code>message</code>, replaces that field in the JSON.
     */
    public ApiParameterError withProperty(String name, @Nullable Object value) {
        return new ApiParameterError(code, parameter, message, rejectedValue, ExtraProperties.with(properties, name, value));
    }
}
