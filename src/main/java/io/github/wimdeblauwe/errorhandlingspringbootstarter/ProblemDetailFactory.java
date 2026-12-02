package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class ProblemDetailFactory {
    private static final Logger LOGGER = LoggerFactory.getLogger(ProblemDetailFactory.class);

    private final ErrorHandlingProperties properties;

    public ProblemDetailFactory(ErrorHandlingProperties properties) {
        this.properties = properties;
    }

    public ProblemDetail build(ApiErrorResponse errorResponse) {
        ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(errorResponse.getHttpStatus(), errorResponse.getMessage());
        problemDetail.setDetail(errorResponse.getMessage());
        try {
            problemDetail.setType(new URI(properties.getProblemDetailTypePrefix() + toKebabCase(errorResponse.getCode())));
        } catch (URISyntaxException ignored) {
            // Ignore invalid URI
        }

        Map<String, @Nullable Object> allProperties = new HashMap<>(errorResponse.getProperties());
        List<ApiFieldError> fieldErrors = errorResponse.getFieldErrors();
        if (!fieldErrors.isEmpty()) {
            allProperties.put("fieldErrors", fieldErrors);
        }
        List<ApiGlobalError> globalErrors = errorResponse.getGlobalErrors();
        if (!globalErrors.isEmpty()) {
            allProperties.put("globalErrors", globalErrors);
        }
        // setProperty() is used because setProperties() does not accept null values
        allProperties.forEach(problemDetail::setProperty);

        return problemDetail;
    }

    private String toKebabCase(String input) {
        if (!properties.isProblemDetailConvertToKebabCase()) {
            return input;
        }
        if (input.isEmpty()) {
            return input;
        }

        String result = input
                .replaceAll("([a-z])([A-Z])", "$1-$2")  // camelCase boundaries
                .replaceAll("([A-Z])([A-Z][a-z])", "$1-$2")  // handle acronyms
                .replaceAll("\\s+", "-")  // spaces to hyphens
                .replace("_", "-")  // underscores to hyphens
                .toLowerCase(Locale.ROOT);
        LOGGER.info("{} -> {}", input, result);
        return result;
    }
}
