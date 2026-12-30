package io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingProperties;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingProperties.IncludeMessage;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.converter.HttpMessageNotReadableException;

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

    /**
     * Returns the message for a response with the given status. Depending on {@code error.handling.response.include-message},
     * this is the message of the exception or the standard text of the status. A message from the properties is always used.
     * <p>
     * An unreadable request body, a value of the wrong type and a failed call to another service have a neutral message, and
     * a message that was generated from the cause is replaced by the one of the cause, unless the property is
     * <code>always</code>.
     */
    @Nullable
    public String getErrorMessage(Throwable exception, HttpStatusCode httpStatus) {
        boolean isOriginalMessage = properties.getResponse().getIncludeMessage() == IncludeMessage.ALWAYS;
        return getErrorMessage(exception, httpStatus, isOriginalMessage ? getOriginalErrorMessage(exception) : getMessageForClient(exception));
    }

    /**
     * An exception that is created with only a cause has a generated message, which starts with the class name of the
     * cause. The message of the cause itself is used instead.
     */
    @Nullable
    private String getMessageForClient(Throwable exception) {
        Throwable current = exception;
        while (true) {
            String neutralMessage = getNeutralMessage(current);
            if (neutralMessage != null) {
                return getErrorMessageIfConfiguredInProperties(current).orElse(neutralMessage);
            }
            Throwable cause = current.getCause();
            if (cause == null || hasText(findErrorMessage(current.getClass(), true)) || !cause.toString().equals(current.getMessage())) {
                return getOriginalErrorMessage(current);
            }
            current = cause;
        }
    }

    /**
     * The messages of these exceptions contain the text of the JSON parser, the names of Java classes, or the URL or the
     * response of another service.
     */
    @Nullable
    private String getNeutralMessage(Throwable exception) {
        if (exception instanceof HttpMessageNotReadableException) {
            return "The request body could not be read";
        }
        if (exception instanceof TypeMismatchException) {
            return "The value could not be converted to the required type";
        }
        if (RemoteCalls.isFailedCall(exception)) {
            return getRemoteCallMessage(exception).orElse("The call to another service failed");
        }
        return null;
    }

    /**
     * Returns the message from the properties for all failed calls to other services. A message for the exception class wins.
     */
    private Optional<String> getRemoteCallMessage(Throwable exception) {
        return Optional.ofNullable(properties.getRemoteCalls().getMessage())
                       .filter(message -> hasText(message) && RemoteCalls.isFailedCall(exception));
    }

    /**
     * The same as {@link #getErrorMessage(Throwable, HttpStatusCode)}, but with another message than the one of the exception.
     */
    @Nullable
    public String getErrorMessage(Throwable exception, HttpStatusCode httpStatus, @Nullable String defaultMessage) {
        return getErrorMessageIfConfiguredInProperties(exception)
                .or(() -> getRemoteCallMessage(exception))
                .orElseGet(() -> isMessageIncluded(httpStatus) ? defaultMessage : getStandardText(httpStatus));
    }

    private boolean isMessageIncluded(HttpStatusCode httpStatus) {
        return switch (properties.getResponse().getIncludeMessage()) {
            case ALWAYS -> true;
            case CLIENT_ERRORS -> !httpStatus.is5xxServerError();
            case NEVER -> false;
        };
    }

    @Nullable
    private static String getStandardText(HttpStatusCode httpStatus) {
        HttpStatus standardStatus = HttpStatus.resolve(httpStatus.value());
        return standardStatus != null ? standardStatus.getReasonPhrase() : null;
    }

    /**
     * Returns the message from the properties, or else the message of the exception, whatever the status of the response is.
     * It can contain details that a client should not see. Use {@link #getErrorMessage(Throwable, HttpStatusCode)} for a
     * response, unless you always want the original message.
     */
    @Nullable
    public String getOriginalErrorMessage(Throwable exception) {
        String message = findErrorMessage(exception.getClass(), true);
        if (hasText(message)) {
            return message;
        }
        return getRemoteCallMessage(exception).orElseGet(exception::getMessage);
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
