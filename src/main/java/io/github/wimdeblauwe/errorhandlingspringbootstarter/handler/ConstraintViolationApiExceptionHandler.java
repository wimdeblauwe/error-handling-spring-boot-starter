package io.github.wimdeblauwe.errorhandlingspringbootstarter.handler;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.*;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorCodeMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorMessageMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.HttpStatusMapper;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.ElementKind;
import jakarta.validation.Path;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * {@link io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiExceptionHandler} for
 * {@link ConstraintViolationException}. This typically happens when there is validation
 * on Spring services that gets triggered.
 *
 * @see BindApiExceptionHandler
 */
public class ConstraintViolationApiExceptionHandler extends AbstractApiExceptionHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(ConstraintViolationApiExceptionHandler.class);
    private final ErrorHandlingProperties properties;

    public ConstraintViolationApiExceptionHandler(ErrorHandlingProperties properties,
                                                  HttpStatusMapper httpStatusMapper,
                                                  ErrorCodeMapper errorCodeMapper,
                                                  ErrorMessageMapper errorMessageMapper) {
        super(httpStatusMapper, errorCodeMapper, errorMessageMapper);
        this.properties = properties;
    }

    @Override
    public boolean canHandle(ErrorContext context) {
        Throwable exception = context.exception();
        return exception instanceof ConstraintViolationException;
    }

    @Override
    public ApiErrorResponse handle(ErrorContext context) {
        Throwable exception = context.exception();
        ConstraintViolationException ex = (ConstraintViolationException) exception;
        boolean isForReturnValue = isForReturnValue(ex);
        HttpStatusCode httpStatus = getHttpStatus(exception, isForReturnValue ? HttpStatus.INTERNAL_SERVER_ERROR : HttpStatus.BAD_REQUEST);
        ApiErrorResponse.Builder response = ApiErrorResponse.builder(httpStatus, getErrorCode(exception))
                                                            .message(getMessage(ex, httpStatus));
        if (isForReturnValue) {
            // The errors are about data of the server. The client can't do anything about them and should not see that data
            return response.build();
        }
        Set<ConstraintViolation<?>> violations = ex.getConstraintViolations();
        violations.stream()
                  // sort violations to ensure deterministic order
                  .sorted(Comparator.comparing(constraintViolation -> constraintViolation.getPropertyPath().toString()))
                  .forEach(constraintViolation -> addError(response, constraintViolation));

        return response.build();
    }

    private void addError(ApiErrorResponse.Builder response, ConstraintViolation<?> constraintViolation) {
        Optional<Path.Node> leafNode = getLeafNode(constraintViolation.getPropertyPath());
        if (leafNode.isEmpty()) {
            LOGGER.warn("Unable to convert constraint violation: {}", constraintViolation);
            return;
        }

        Path.Node node = leafNode.get();
        ElementKind elementKind = node.getKind();
        if (elementKind == ElementKind.PROPERTY) {
            response.fieldError(new ApiFieldError(getCode(constraintViolation),
                                                  node.toString(),
                                                  getMessage(constraintViolation),
                                                  constraintViolation.getInvalidValue(),
                                                  getPath(constraintViolation)));
        } else if (elementKind == ElementKind.BEAN || elementKind == ElementKind.CROSS_PARAMETER) {
            response.globalError(new ApiGlobalError(getCode(constraintViolation),
                                                    getMessage(constraintViolation)));
        } else if (elementKind == ElementKind.PARAMETER) {
            response.parameterError(new ApiParameterError(getCode(constraintViolation),
                                                          node.toString(),
                                                          getMessage(constraintViolation),
                                                          constraintViolation.getInvalidValue()));
        } else {
            LOGGER.warn("Unable to convert constraint violation with element kind {}: {}", elementKind, constraintViolation);
        }
    }

    /**
     * The arguments and the return value of a method are never validated together, so one violation is enough to know it.
     */
    private static boolean isForReturnValue(ConstraintViolationException exception) {
        return exception.getConstraintViolations().stream()
                        .flatMap(violation -> StreamSupport.stream(violation.getPropertyPath().spliterator(), false))
                        .anyMatch(node -> node.getKind() == ElementKind.RETURN_VALUE);
    }

    private Optional<Path.Node> getLeafNode(Path path) {
        return StreamSupport.stream(path.spliterator(), false).reduce((a, b) -> b);
    }

    @Nullable
    private String getPath(ConstraintViolation<?> constraintViolation) {
        if (!properties.getResponse().isIncludePath()) {
            return null;
        }

        return getPathWithoutPrefix(constraintViolation.getPropertyPath());
    }

    /**
     * This method will truncate the first 2 parts of the full property path if the violation is about a method, so the
     * method name and argument name are not visible in the returned path. Without a method, for example when an entity is
     * saved, all parts belong to the field.
     *
     * @param path the full property path of the constraint violation
     * @return The truncated property path
     */
    private String getPathWithoutPrefix(Path path) {
        ElementKind firstKind = path.iterator().next().getKind();
        if (firstKind != ElementKind.METHOD && firstKind != ElementKind.CONSTRUCTOR) {
            return path.toString();
        }
        String collect = StreamSupport.stream(path.spliterator(), false)
                                      .limit(2)
                                      .map(Path.Node::getName)
                                      .collect(Collectors.joining("."));
        String substring = path.toString().substring(collect.length());
        return substring.startsWith(".") ? substring.substring(1) : substring;
    }

    private String getCode(ConstraintViolation<?> constraintViolation) {
        String code = constraintViolation.getConstraintDescriptor().getAnnotation().annotationType().getSimpleName();
        return errorCodeMapper.getErrorCode(getFieldSpecificCodes(constraintViolation, code), code);
    }

    @Nullable
    private String getMessage(ConstraintViolation<?> constraintViolation) {
        String code = constraintViolation.getConstraintDescriptor().getAnnotation().annotationType().getSimpleName();
        return errorMessageMapper.getErrorMessage(getFieldSpecificCodes(constraintViolation, code), code, constraintViolation.getMessage());
    }

    private static List<String> getFieldSpecificCodes(ConstraintViolation<?> constraintViolation, String code) {
        List<String> result = new ArrayList<>();
        result.add(constraintViolation.getPropertyPath() + "." + code);
        String field = getField(constraintViolation.getPropertyPath());
        if (!field.isEmpty()) {
            result.add(field + "." + code);
        }
        return result;
    }

    /**
     * Returns the path without the method and its argument, in the same notation as
     * {@link org.springframework.validation.FieldError#getField()}. If the argument itself is invalid, then this is the
     * name of the argument. For an invalid class, the result is empty.
     */
    private static String getField(Path path) {
        StringBuilder result = new StringBuilder();
        for (Iterator<Path.Node> nodes = path.iterator(); nodes.hasNext(); ) {
            Path.Node node = nodes.next();
            boolean isPartOfField = switch (node.getKind()) {
                case PROPERTY -> true;
                case PARAMETER -> !nodes.hasNext();
                default -> false;
            };
            if (isPartOfField) {
                if (!result.isEmpty()) {
                    if (node.isInIterable()) {
                        // This is the position of the node in the previous one, such as kids[0].name
                        Object position = node.getIndex() != null ? node.getIndex() : node.getKey();
                        result.append('[').append(position != null ? position : "").append(']');
                    }
                    result.append('.');
                }
                result.append(node.getName());
            }
        }
        return result.toString();
    }

    @Nullable
    private String getMessage(ConstraintViolationException exception, HttpStatusCode httpStatus) {
        return errorMessageMapper.getErrorMessage(exception, httpStatus,
                                                  "Validation failed. Error count: " + exception.getConstraintViolations().size());
    }
}
