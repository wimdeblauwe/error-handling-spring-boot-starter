package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.jspecify.annotations.Nullable;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.util.ClassUtils;
import org.springframework.util.ObjectUtils;
import org.springframework.util.StringUtils;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.MethodValidationResult;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Creates the line in the logging that describes what went wrong with a request. For example:
 * <pre>
 * POST /users failed with 400 VALIDATION_FAILED: 1 error: name must not be blank [REQUIRED_NOT_BLANK] (MethodArgumentNotValidException)
 * </pre>
 */
class LogMessageFactory {
    private static final int MAX_ERRORS = 10;
    private static final int MAX_REJECTED_VALUE_LENGTH = 100;
    private static final Pattern LINE_BREAKS = Pattern.compile("\\R|\\p{Cntrl}");
    private static final String TYPE_MISMATCH_MESSAGE = "could not be converted to the required type";

    private final ErrorHandlingProperties properties;

    LogMessageFactory(ErrorHandlingProperties properties) {
        this.properties = properties;
    }

    /**
     * @param errorResponse   the response that the client gets, for the status and the code
     * @param handlerResponse the response before it was customized, for the errors. A customizer can remove those
     * @param includeMessage  whether to include the message of the exception. It is not needed if the stack trace is logged,
     *                        because that starts with the message
     */
    String create(ErrorContext context, ApiErrorResponse errorResponse, ApiErrorResponse handlerResponse, boolean includeMessage) {
        Throwable exception = context.exception();
        StringBuilder line = new StringBuilder("%s %s failed with %d %s".formatted(
                context.method(), context.path(), errorResponse.getHttpStatus().value(), errorResponse.getCode()));
        List<String> errors = describeErrors(handlerResponse, exception);
        if (!errors.isEmpty()) {
            line.append(": ").append(summarize(errors));
        } else if (includeMessage && StringUtils.hasText(exception.getMessage())) {
            line.append(": ").append(exception.getMessage());
        }
        line.append(" (").append(ClassUtils.getShortName(exception.getClass())).append(')');
        // A line break in a value that the client sent could be used to fake a log entry
        return LINE_BREAKS.matcher(line).replaceAll(" ");
    }

    private static String summarize(List<String> errors) {
        String count = errors.size() == 1 ? "1 error: " : errors.size() + " errors: ";
        String more = errors.size() > MAX_ERRORS ? "; and " + (errors.size() - MAX_ERRORS) + " more" : "";
        return count + errors.stream().limit(MAX_ERRORS).collect(Collectors.joining("; ")) + more;
    }

    private List<String> describeErrors(ApiErrorResponse response, Throwable exception) {
        List<String> errors = new ArrayList<>();
        for (ApiFieldError error : response.getFieldErrors()) {
            String field = error.getPath() != null ? error.getPath() : error.getProperty();
            errors.add(describeError(field, getMessage(error, exception), error.getCode(), error.getRejectedValue()));
        }
        for (ApiGlobalError error : response.getGlobalErrors()) {
            errors.add(describeError(null, error.getMessage(), error.getCode(), null));
        }
        for (ApiParameterError error : response.getParameterErrors()) {
            errors.add(describeError(error.getParameter(), error.getMessage(), error.getCode(), error.getRejectedValue()));
        }
        if (errors.isEmpty()) {
            // Another handler created the response, or the errors are not for the client
            getErrors(exception).forEach(error -> errors.add(describeError(error)));
        }
        return errors;
    }

    private static List<? extends MessageSourceResolvable> getErrors(Throwable exception) {
        if (exception instanceof BindingResult bindingResult) {
            return bindingResult.getAllErrors();
        }
        if (exception instanceof MethodValidationResult validationResult) {
            return validationResult.getAllErrors();
        }
        return List.of();
    }

    private String describeError(MessageSourceResolvable error) {
        String code = getCode(error);
        if (error instanceof FieldError fieldError) {
            String message = isValueInMessage(fieldError) ? TYPE_MISMATCH_MESSAGE : fieldError.getDefaultMessage();
            return describeError(fieldError.getField(), message, code, fieldError.getRejectedValue());
        }
        return describeError(null, error.getDefaultMessage(), code, null);
    }

    @Nullable
    private static String getCode(MessageSourceResolvable error) {
        if (error instanceof ObjectError objectError) {
            return objectError.getCode();
        }
        // The last one is the annotation, sometimes followed by a type, such as Size.java.lang.String for a return value
        String[] codes = error.getCodes();
        return codes != null && codes.length > 0 ? codes[codes.length - 1].split("\\.")[0] : null;
    }

    private String describeError(@Nullable String name, @Nullable String message, @Nullable String code, @Nullable Object rejectedValue) {
        List<String> parts = new ArrayList<>();
        if (name != null) {
            parts.add(name);
        }
        if (message != null) {
            parts.add(message);
        }
        if (code != null) {
            parts.add("[" + code + "]");
        }
        if (rejectedValue != null && properties.getLogging().isIncludeRejectedValue()) {
            parts.add("rejected value: " + StringUtils.truncate(ObjectUtils.nullSafeToString(rejectedValue), MAX_REJECTED_VALUE_LENGTH));
        }
        return String.join(" ", parts);
    }

    @Nullable
    private String getMessage(ApiFieldError error, Throwable exception) {
        // The response has the original message with response.include-message=always
        boolean isValueInMessage = exception instanceof BindingResult bindingResult
                && bindingResult.getFieldErrors(error.getProperty()).stream()
                                .anyMatch(fieldError -> isValueInMessage(fieldError)
                                        && ObjectUtils.nullSafeEquals(fieldError.getDefaultMessage(), error.getMessage()));
        return isValueInMessage ? TYPE_MISMATCH_MESSAGE : error.getMessage();
    }

    /**
     * The message of a failed conversion contains the value, which can be a password or personal data.
     */
    private boolean isValueInMessage(FieldError fieldError) {
        return fieldError.isBindingFailure() && !properties.getLogging().isIncludeRejectedValue();
    }
}
