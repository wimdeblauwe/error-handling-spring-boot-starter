package io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper;

import java.util.Map;

/**
 * The codes and messages that the library uses when the application does not configure them. The classes are not
 * referenced, because they might not be on the classpath.
 */
final class BuiltInErrors {

    /**
     * Codes by the name of an exception class.
     */
    static final Map<String, String> CODES = Map.ofEntries(
            Map.entry("org.springframework.web.bind.MethodArgumentNotValidException", "VALIDATION_FAILED"),
            Map.entry("org.springframework.web.method.annotation.HandlerMethodValidationException", "VALIDATION_FAILED"),
            Map.entry("org.springframework.http.converter.HttpMessageNotReadableException", "MESSAGE_NOT_READABLE"),
            Map.entry("jakarta.validation.ConstraintViolationException", "VALIDATION_FAILED"),
            Map.entry("org.springframework.beans.TypeMismatchException", "TYPE_MISMATCH"),
            Map.entry("org.springframework.web.method.annotation.MethodArgumentTypeMismatchException", "ARGUMENT_TYPE_MISMATCH"),
            Map.entry("org.springframework.security.access.AccessDeniedException", "ACCESS_DENIED"),
            Map.entry("org.springframework.security.authentication.AccountExpiredException", "ACCOUNT_EXPIRED"),
            Map.entry("org.springframework.security.authentication.AuthenticationCredentialsNotFoundException", "AUTH_CREDENTIALS_NOT_FOUND"),
            Map.entry("org.springframework.security.authentication.AuthenticationServiceException", "AUTH_SERVICE_ERROR"),
            Map.entry("org.springframework.security.authentication.BadCredentialsException", "BAD_CREDENTIALS"),
            Map.entry("org.springframework.security.core.userdetails.UsernameNotFoundException", "USERNAME_NOT_FOUND"),
            Map.entry("org.springframework.security.authentication.InsufficientAuthenticationException", "UNAUTHORIZED"),
            Map.entry("org.springframework.security.authentication.LockedException", "ACCOUNT_LOCKED"),
            Map.entry("org.springframework.security.authentication.DisabledException", "ACCOUNT_DISABLED"),
            Map.entry("org.springframework.validation.BindException", "VALIDATION_FAILED"),
            Map.entry("org.springframework.web.bind.support.WebExchangeBindException", "VALIDATION_FAILED"),
            Map.entry("org.springframework.web.bind.MissingServletRequestParameterException", "VALIDATION_FAILED"),
            Map.entry("org.springframework.web.bind.MissingMatrixVariableException", "VALIDATION_FAILED"),
            Map.entry("org.springframework.web.bind.MissingRequestCookieException", "VALIDATION_FAILED"),
            Map.entry("org.springframework.web.bind.MissingRequestHeaderException", "VALIDATION_FAILED"),
            Map.entry("org.springframework.orm.ObjectOptimisticLockingFailureException", "OPTIMISTIC_LOCKING_ERROR"),
            Map.entry("org.springframework.web.server.ServerWebInputException", "VALIDATION_FAILED"),
            Map.entry("org.springframework.web.server.MissingRequestValueException", "VALIDATION_FAILED"));

    /**
     * Codes by the name of a validation annotation.
     */
    static final Map<String, String> VALIDATION_CODES = Map.ofEntries(
            Map.entry("AssertFalse", "REQUIRED_FALSE"),
            Map.entry("AssertTrue", "REQUIRED_TRUE"),
            Map.entry("DecimalMax", "DECIMAL_VALUE_GREATER_THAN_MAX"),
            Map.entry("DecimalMin", "DECIMAL_VALUE_LESS_THAN_MIN"),
            Map.entry("Digits", "INVALID_DIGITS"),
            Map.entry("Email", "INVALID_EMAIL"),
            Map.entry("Future", "DATE_SHOULD_BE_IN_FUTURE"),
            Map.entry("FutureOrPresent", "DATE_SHOULD_BE_PRESENT_OR_IN_FUTURE"),
            Map.entry("Max", "VALUE_GREATER_THAN_MAX"),
            Map.entry("Min", "VALUE_LESS_THAN_MIN"),
            Map.entry("Negative", "VALUE_SHOULD_BE_NEGATIVE"),
            Map.entry("NegativeOrZero", "VALUE_SHOULD_BE_NEGATIVE_OR_ZERO"),
            Map.entry("NotBlank", "REQUIRED_NOT_BLANK"),
            Map.entry("NotEmpty", "REQUIRED_NOT_EMPTY"),
            Map.entry("NotNull", "REQUIRED_NOT_NULL"),
            Map.entry("Null", "REQUIRED_NULL"),
            Map.entry("Past", "DATE_SHOULD_BE_IN_PAST"),
            Map.entry("PastOrPresent", "DATE_SHOULD_BE_PRESENT_OR_IN_PAST"),
            Map.entry("Pattern", "REGEX_PATTERN_VALIDATION_FAILED"),
            Map.entry("Positive", "VALUE_SHOULD_BE_POSITIVE"),
            Map.entry("PositiveOrZero", "VALUE_SHOULD_BE_POSITIVE_OR_ZERO"),
            Map.entry("Size", "INVALID_SIZE"));

    /**
     * Messages by the name of an exception class.
     */
    static final Map<String, String> MESSAGES = Map.ofEntries(
            Map.entry("org.springframework.web.method.annotation.HandlerMethodValidationException", "There was a validation failure."));

    private BuiltInErrors() {
    }
}
