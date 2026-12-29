package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.source.ConfigurationPropertyName;

import java.util.List;
import java.util.Locale;

/**
 * A property of version 5 that no longer exists. The names must match the ones in
 * {@code additional-spring-configuration-metadata.json}.
 *
 * @param name        the name of the property, or the name of a map
 * @param replacement the name of the new property
 */
record RemovedProperty(ConfigurationPropertyName name, ConfigurationPropertyName replacement) {

    static final ConfigurationPropertyName DEFAULT_CODE_STRATEGY = ConfigurationPropertyName.of("error.handling.default-code-strategy");

    static final List<RemovedProperty> ALL = List.of(
            renamed("default-error-code-strategy", "default-code-strategy"),
            renamed("search-super-class-hierarchy", "match-superclasses"),
            renamed("handle-filter-chain-exceptions", "servlet.handle-filter-exceptions"));

    private static RemovedProperty renamed(String name, String replacement) {
        return new RemovedProperty(ConfigurationPropertyName.of("error.handling." + name),
                                   ConfigurationPropertyName.of("error.handling." + replacement));
    }

    boolean matches(ConfigurationPropertyName candidate) {
        return name.equals(candidate) || name.isAncestorOf(candidate);
    }

    /**
     * The new name for a property that matches. For a map, the key stays the same.
     */
    ConfigurationPropertyName newName(ConfigurationPropertyName match) {
        return name.equals(match) ? replacement : replacement.append(match.subName(name.getNumberOfElements()));
    }

    /**
     * Whether the value is one that no longer exists, so that only changing the name is not enough.
     */
    boolean hasRemovedValue(@Nullable Object value) {
        return replacement.equals(DEFAULT_CODE_STRATEGY) && isFullQualifiedName(value);
    }

    /**
     * Explains how to configure the same thing now.
     */
    String advice(ConfigurationPropertyName match, @Nullable Object value) {
        if (hasRemovedValue(value)) {
            return fullyQualifiedNameAdvice();
        }
        return "Use %s=%s".formatted(newName(match), value);
    }

    static String fullyQualifiedNameAdvice() {
        return "Use %s=FULLY_QUALIFIED_NAME. Note that the value changed too: it starts with FULLY now, not with FULL"
                .formatted(DEFAULT_CODE_STRATEGY);
    }

    /**
     * Spring Boot also accepts other notations for the value of an enum, such as full-qualified-name.
     */
    static boolean isFullQualifiedName(@Nullable Object value) {
        return value != null && value.toString().replaceAll("[^A-Za-z]", "").toLowerCase(Locale.ROOT).equals("fullqualifiedname");
    }
}
