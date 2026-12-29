package io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingProperties;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ResponseErrorCode;
import org.jspecify.annotations.Nullable;
import org.springframework.core.annotation.AnnotationUtils;

import java.util.List;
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
        return switch (properties.getDefaultCodeStrategy()) {
            case FULLY_QUALIFIED_NAME -> exception.getClass().getName();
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

    /**
     * Returns the code for a validation annotation on a field.
     *
     * @param fieldSpecificErrorCode the field and the name of the annotation, such as {@code password.Pattern}
     * @param errorCode              the name of the annotation
     */
    public String getErrorCode(String fieldSpecificErrorCode, String errorCode) {
        return getErrorCode(List.of(fieldSpecificErrorCode), errorCode);
    }

    /**
     * Returns the code for a validation annotation on a field that can be configured in several ways.
     *
     * @param fieldSpecificErrorCodes the field and the name of the annotation, the first one that is configured is used
     * @param errorCode               the name of the annotation
     */
    public String getErrorCode(List<String> fieldSpecificErrorCodes, String errorCode) {
        for (String fieldSpecificErrorCode : fieldSpecificErrorCodes) {
            if (properties.getValidation().getCodes().containsKey(fieldSpecificErrorCode)) {
                return properties.getValidation().getCodes().get(fieldSpecificErrorCode);
            }
        }

        return getErrorCode(errorCode);
    }

    /**
     * Returns the code for a validation annotation.
     *
     * @param errorCode the name of the annotation
     */
    public String getErrorCode(String errorCode) {
        if (properties.getValidation().getCodes().containsKey(errorCode)) {
            return properties.getValidation().getCodes().get(errorCode);
        }

        return BuiltInErrors.VALIDATION_CODES.getOrDefault(errorCode, errorCode);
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

        if (properties.isMatchSuperclasses()) {
            return findErrorCode(exceptionClass.getSuperclass(), includeBuiltIn);
        } else {
            return null;
        }
    }

}
