package io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingProperties;
import org.jspecify.annotations.Nullable;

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
        String code = getErrorMessageFromProperties(exception.getClass());
        if (hasText(code)) {
            return code;
        }
        return exception.getMessage();
    }

    public Optional<String> getErrorMessageIfConfiguredInProperties(Throwable exception) {
        // An empty value in the properties resets to the default message
        return Optional.ofNullable(getErrorMessageFromProperties(exception.getClass()))
                       .filter(message -> hasText(message));
    }

    @Nullable
    public String getErrorMessage(String fieldSpecificCode, String code, @Nullable String defaultMessage) {
        if (properties.getMessages().containsKey(fieldSpecificCode)) {
            return properties.getMessages().get(fieldSpecificCode);
        }

        return getErrorMessage(code, defaultMessage);
    }

    @Nullable
    public String getErrorMessage(String code, @Nullable String defaultMessage) {
        if (properties.getMessages().containsKey(code)) {
            return properties.getMessages().get(code);
        }

        return defaultMessage;
    }

    @Nullable
    private String getErrorMessageFromProperties(@Nullable Class<?> exceptionClass) {
        if (exceptionClass == null) {
            return null;
        }
        String exceptionClassName = exceptionClass.getName();
        if (properties.getMessages().containsKey(exceptionClassName)) {
            return properties.getMessages().get(exceptionClassName);
        }
        if (properties.isSearchSuperClassHierarchy()) {
            return getErrorMessageFromProperties(exceptionClass.getSuperclass());
        } else {
            return null;
        }
    }
}
