package io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiErrorResponse;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingFacade;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.support.RequestContextUtils;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Handles exceptions in places where Spring MVC can't write the response, such as filters and Spring Security. The
 * response is the same as for an exception from a controller.
 */
public class ServletErrorHandler {

    private final ErrorHandlingFacade errorHandlingFacade;
    private final ServletResponseFactory responseFactory;
    private final ObjectMapper objectMapper;

    public ServletErrorHandler(ErrorHandlingFacade errorHandlingFacade, ServletResponseFactory responseFactory, ObjectMapper objectMapper) {
        this.errorHandlingFacade = errorHandlingFacade;
        this.responseFactory = responseFactory;
        this.objectMapper = objectMapper;
    }

    /**
     * Handles the exception and writes the response as JSON in UTF-8. A body that was written before, but not sent to
     * the client yet, is replaced. The headers that were already set are kept.
     *
     * @return false if nothing was written, because the response was already sent to the client. The exception is
     * handled and logged in that case too.
     */
    public boolean handle(Throwable exception, HttpServletRequest request, HttpServletResponse response) throws IOException {
        ApiErrorResponse errorResponse = errorHandlingFacade.handle(
                ServletErrorContexts.create(exception, request, RequestContextUtils.getLocale(request)));

        if (response.isCommitted()) {
            return false;
        }

        ResponseEntity<?> entity = ResponseEntities.create(responseFactory, errorResponse);
        byte[] body = entity.hasBody() ? objectMapper.writeValueAsBytes(entity.getBody()) : new byte[0];

        response.resetBuffer();
        response.setStatus(entity.getStatusCode().value());
        writeHeaders(entity.getHeaders(), response);
        writeBody(body, response);
        return true;
    }

    private static void writeHeaders(HttpHeaders headers, HttpServletResponse response) {
        headers.forEach((name, values) -> {
            response.setHeader(name, values.get(0));
            values.stream().skip(1).forEach(value -> response.addHeader(name, value));
        });
        MediaType contentType = headers.getContentType();
        response.setContentType(contentType != null ? contentType.toString() : MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
    }

    private static void writeBody(byte[] body, HttpServletResponse response) throws IOException {
        // The length is set explicitly, because the code that failed might have set the length of its own body
        try {
            var outputStream = response.getOutputStream();
            response.setContentLength(body.length);
            outputStream.write(body);
        } catch (IllegalStateException e) {
            // The code that failed already used the writer. Its encoding can't be changed anymore
            String text = new String(body, StandardCharsets.UTF_8);
            response.setContentLength(text.getBytes(response.getCharacterEncoding()).length);
            response.getWriter().write(text);
        }
    }
}
