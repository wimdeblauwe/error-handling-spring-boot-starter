package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.source.ConfigurationProperty;
import org.springframework.boot.context.properties.source.ConfigurationPropertyName;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

/**
 * A property of version 5 that no longer exists. The names must match the ones in
 * {@code additional-spring-configuration-metadata.json}.
 *
 * @param name        the name of the property, or the name of a map or list
 * @param replacement the name of the new property
 * @param conversion  converts the old value to what comes after the name of the new property, or null if only the name
 *                    is different
 */
record RemovedProperty(ConfigurationPropertyName name, ConfigurationPropertyName replacement,
                       @Nullable UnaryOperator<String> conversion) {

    static final ConfigurationPropertyName DEFAULT_CODE_STRATEGY = ConfigurationPropertyName.of("error.handling.default-code-strategy");

    static final List<RemovedProperty> ALL = List.of(
            renamed("default-error-code-strategy", "default-code-strategy"),
            renamed("search-super-class-hierarchy", "match-superclasses"),
            renamed("handle-filter-chain-exceptions", "servlet.handle-filter-exceptions"),
            replaced("exception-logging", "logging.detail", value -> switch (normalize(value)) {
                case "nologging" -> "=none";
                case "withstacktrace" -> "=stacktrace";
                default -> "=message";
            }),
            replaced("full-stacktrace-classes", "logging.detail-by-exception", value -> "." + value + "=stacktrace"),
            replaced("full-stacktrace-http-statuses", "logging.detail-by-http-status", value -> "." + value + "=stacktrace"),
            renamed("log-levels", "logging.level-by-http-status"),
            renamed("http-status-in-json-response", "response.include-status"),
            renamed("add-path-to-error", "response.include-path"),
            renamed("json-field-names.code", "response.field-names.code"),
            renamed("json-field-names.message", "response.field-names.message"),
            renamed("json-field-names.field-errors", "response.field-names.field-errors"),
            renamed("json-field-names.global-errors", "response.field-names.global-errors"),
            renamed("json-field-names.parameter-errors", "response.field-names.parameter-errors"),
            replaced("use-problem-detail-format", "response.format", value -> value.equalsIgnoreCase("true") ? "=problem-detail" : "=standard"),
            renamed("problem-detail-type-prefix", "response.problem-detail.type-prefix"),
            renamed("problem-detail-convert-to-kebab-case", "response.problem-detail.kebab-case-type"));

    private static RemovedProperty renamed(String name, String replacement) {
        return replaced(name, replacement, null);
    }

    private static RemovedProperty replaced(String name, String replacement, @Nullable UnaryOperator<String> conversion) {
        return new RemovedProperty(ConfigurationPropertyName.of("error.handling." + name),
                                   ConfigurationPropertyName.of("error.handling." + replacement),
                                   conversion);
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
     * Whether changing the name of the property is enough.
     */
    boolean isOnlyRenamed(@Nullable Object value) {
        return conversion == null && !(replacement.equals(DEFAULT_CODE_STRATEGY) && isFullQualifiedName(value));
    }

    /**
     * Explains how to configure the same thing now.
     */
    String advice(ConfigurationPropertyName match, @Nullable Object value) {
        if (conversion != null) {
            // A list can also be configured as one value with commas
            return Arrays.stream(String.valueOf(value).split(","))
                         .map(element -> replacement + conversion.apply(element.trim()))
                         .collect(Collectors.joining(" and ", "Use ", ""));
        }
        return isOnlyRenamed(value) ? "Use %s=%s".formatted(format(newName(match)), value) : fullyQualifiedNameAdvice();
    }

    /**
     * Formats the name as it is in the configuration. The {@code toString()} method changes the keys of maps to
     * lowercase.
     */
    private static String format(ConfigurationPropertyName name) {
        StringBuilder result = new StringBuilder();
        for (int index = 0; index < name.getNumberOfElements(); index++) {
            String element = name.getElement(index, ConfigurationPropertyName.Form.ORIGINAL);
            if (name.chop(index + 1).isLastElementIndexed()) {
                result.append('[').append(element).append(']');
            } else {
                result.append(index > 0 ? "." : "").append(element);
            }
        }
        return result.toString();
    }

    /**
     * Describes the property with its value, and with the place where it is configured.
     */
    static String describe(ConfigurationProperty property) {
        String origin = property.getOrigin() != null ? " (" + property.getOrigin() + ")" : "";
        return "%s=%s%s".formatted(format(property.getName()), property.getValue(), origin);
    }

    static String fullyQualifiedNameAdvice() {
        return "Use %s=FULLY_QUALIFIED_NAME. Note that the value changed too: it starts with FULLY now, not with FULL"
                .formatted(DEFAULT_CODE_STRATEGY);
    }

    static boolean isFullQualifiedName(@Nullable Object value) {
        return value != null && normalize(value.toString()).equals("fullqualifiedname");
    }

    /**
     * Spring Boot accepts several notations for the value of an enum, such as NO_LOGGING and no-logging.
     */
    private static String normalize(String value) {
        return value.replaceAll("[^A-Za-z]", "").toLowerCase(Locale.ROOT);
    }
}
