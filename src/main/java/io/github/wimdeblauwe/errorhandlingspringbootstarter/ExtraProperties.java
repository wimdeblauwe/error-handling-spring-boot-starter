package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Creates the read-only maps with the extra properties of the field, global and parameter errors.
 */
final class ExtraProperties {

    private ExtraProperties() {
    }

    static Map<String, @Nullable Object> with(Map<String, @Nullable Object> properties, String name, @Nullable Object value) {
        Map<String, @Nullable Object> result = new LinkedHashMap<>(properties);
        result.put(Objects.requireNonNull(name, "name"), value);
        return Collections.unmodifiableMap(result);
    }
}
