package io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class FilterChainExceptionHandlerFilter extends OncePerRequestFilter {

    private final ServletErrorHandler errorHandler;

    public FilterChainExceptionHandlerFilter(ServletErrorHandler errorHandler) {
        this.errorHandler = errorHandler;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        try {
            filterChain.doFilter(request, response);
        } catch (Exception ex) {
            if (!errorHandler.handle(ex, request, response)) {
                // Part of the response was already sent. The server has to close the connection, otherwise the client
                // might think that the response is complete
                throw ex;
            }
        }
    }
}
