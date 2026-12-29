package io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingProperties;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;

import static org.springframework.util.StringUtils.hasText;

/**
 * This class contains the logic for getting the matching error message for the given {@link Throwable}.
 */
public class ErrorMessageMapper {
    private final ErrorHandlingProperties properties;

    public ErrorMessageMapper(ErrorHandlingProperties properties) {
        this.properties = properties;
    }

    @Nullable
    public String getErrorMessage(Throwable exception) {
        String message = findErrorMessage(exception.getClass(), true);
        if (hasText(message)) {
            return message;
        }
        return exception.getMessage();
    }

    /**
     * Returns the message from the properties. The messages that are built into the library are not used.
     */
    public Optional<String> getErrorMessageIfConfiguredInProperties(Throwable exception) {
        // An empty value in the properties resets to the default message
        return Optional.ofNullable(findErrorMessage(exception.getClass(), false))
                       .filter(message -> hasText(message));
    }

    /**
     * Returns the message for a validation annotation on a field.
     *
     * @param fieldSpecificCode the field and the name of the annotation, such as {@code password.Pattern}
     * @param code              the name of the annotation
     */
    @Nullable
    public String getErrorMessage(String fieldSpecificCode, String code, @Nullable String defaultMessage) {
        return getErrorMessage(List.of(fieldSpecificCode), code, defaultMessage);
    }

    /**
     * Returns the message for a validation annotation on a field that can be configured in several ways.
     *
     * @param fieldSpecificCodes the field and the name of the annotation, the first one that is configured is used
     * @param code               the name of the annotation
     */
    @Nullable
    public String getErrorMessage(List<String> fieldSpecificCodes, String code, @Nullable String defaultMessage) {
        for (String fieldSpecificCode : fieldSpecificCodes) {
            if (properties.getValidation().getMessages().containsKey(fieldSpecificCode)) {
                return properties.getValidation().getMessages().get(fieldSpecificCode);
            }
        }

        return getErrorMessage(code, defaultMessage);
    }

    /**
     * Returns the message for a validation annotation.
     *
     * @param code the name of the annotation
     */
    @Nullable
    public String getErrorMessage(String code, @Nullable String defaultMessage) {
        if (properties.getValidation().getMessages().containsKey(code)) {
            return properties.getValidation().getMessages().get(code);
        }

        return defaultMessage;
    }

    @Nullable
    private String findErrorMessage(@Nullable Class<?> exceptionClass, boolean includeBuiltIn) {
        if (exceptionClass == null) {
            return null;
        }
        String exceptionClassName = exceptionClass.getName();
        if (properties.getMessages().containsKey(exceptionClassName)) {
            return properties.getMessages().get(exceptionClassName);
        }
        if (BuiltInErrors.MESSAGES.containsKey(exceptionClassName)) {
            // Also stop here if it is not wanted, because it is more specific than what is configured for a superclass
            return includeBuiltIn ? BuiltInErrors.MESSAGES.get(exceptionClassName) : null;
        }
        if (properties.isMatchSuperclasses()) {
            return findErrorMessage(exceptionClass.getSuperclass(), includeBuiltIn);
        } else {
            return null;
        }
    }
}
