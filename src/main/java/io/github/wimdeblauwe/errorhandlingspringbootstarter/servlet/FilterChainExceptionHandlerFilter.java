package io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiErrorResponse;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingFacade;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.support.RequestContextUtils;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class FilterChainExceptionHandlerFilter extends OncePerRequestFilter {

    private final ErrorHandlingFacade errorHandlingFacade;
    private final ObjectMapper objectMapper;

    public FilterChainExceptionHandlerFilter(ErrorHandlingFacade errorHandlingFacade, ObjectMapper objectMapper) {
        this.errorHandlingFacade = errorHandlingFacade;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws IOException {

        try {
            filterChain.doFilter(request, response);
        } catch (Exception ex) {
            ApiErrorResponse errorResponse = errorHandlingFacade.handle(
                    ServletErrorContexts.create(ex, request, RequestContextUtils.getLocale(request)));
            response.setStatus(errorResponse.getHttpStatus().value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            var jsonResponseBody = objectMapper.writeValueAsString(errorResponse);
            response.getWriter().write(jsonResponseBody);
        }
    }
}
