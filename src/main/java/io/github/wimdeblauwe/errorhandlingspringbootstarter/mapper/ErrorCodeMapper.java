package io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingProperties;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ResponseErrorCode;
import org.jspecify.annotations.Nullable;
import org.springframework.core.annotation.AnnotationUtils;

import java.util.Locale;
import java.util.Optional;

/**
 * This class contains the logic for getting the matching error code for the given {@link Throwable}.
 */
public class ErrorCodeMapper {

    private final ErrorHandlingProperties properties;

    public ErrorCodeMapper(ErrorHandlingProperties properties) {
        this.properties = properties;
    }

    public String getErrorCode(Throwable exception) {
        String code = findErrorCode(exception.getClass(), true);
        if (code != null) {
            return code;
        }
        return switch (properties.getDefaultErrorCodeStrategy()) {
            case FULL_QUALIFIED_NAME -> exception.getClass().getName();
            case ALL_CAPS -> convertToAllCaps(exception.getClass().getSimpleName());
        };
    }

    /**
     * Returns the code from the properties or from a {@link ResponseErrorCode} annotation. The codes that are built into
     * the library are not used.
     */
    public Optional<String> getConfiguredErrorCode(Throwable exception) {
        return Optional.ofNullable(findErrorCode(exception.getClass(), false));
    }

    public String getErrorCode(String fieldSpecificErrorCode, String errorCode) {
        if (properties.getCodes().containsKey(fieldSpecificErrorCode)) {
            return properties.getCodes().get(fieldSpecificErrorCode);
        }

        return getErrorCode(errorCode);
    }

    public String getErrorCode(String errorCode) {
        if (properties.getCodes().containsKey(errorCode)) {
            return properties.getCodes().get(errorCode);
        }

        return BuiltInErrors.CODES.getOrDefault(errorCode, errorCode);
    }

    private String convertToAllCaps(String exceptionClassName) {
        String result = exceptionClassName.replaceFirst("Exception$", "");
        result = result.replaceAll("([a-z])([A-Z]+)", "$1_$2").toUpperCase(Locale.ENGLISH);
        return result;
    }

    @Nullable
    private String findErrorCode(@Nullable Class<?> exceptionClass, boolean includeBuiltIn) {
        if (exceptionClass == null) {
            return null;
        }
        String exceptionClassName = exceptionClass.getName();
        if (properties.getCodes().containsKey(exceptionClassName)) {
            return properties.getCodes().get(exceptionClassName);
        }
        if (BuiltInErrors.CODES.containsKey(exceptionClassName)) {
            // Also stop here if it is not wanted, because it is more specific than what is configured for a superclass
            return includeBuiltIn ? BuiltInErrors.CODES.get(exceptionClassName) : null;
        }
        ResponseErrorCode errorCodeAnnotation = AnnotationUtils.getAnnotation(exceptionClass, ResponseErrorCode.class);
        if (errorCodeAnnotation != null) {
            return errorCodeAnnotation.value();
        }

        if (properties.isSearchSuperClassHierarchy()) {
            return findErrorCode(exceptionClass.getSuperclass(), includeBuiltIn);
        } else {
            return null;
        }
    }

}
