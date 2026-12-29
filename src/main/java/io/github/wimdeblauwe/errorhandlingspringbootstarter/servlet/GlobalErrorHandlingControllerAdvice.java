package io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingFacade;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.web.bind.annotation.ControllerAdvice;

/**
 * Also handles the exceptions that don't come from a REST controller, such as those for an unknown URL. It is used if
 * <code>error.handling.servlet.scope</code> is <code>all</code>.
 */
@ControllerAdvice
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnProperty(value = "error.handling.servlet.scope", havingValue = "all")
class GlobalErrorHandlingControllerAdvice extends ErrorHandlingControllerAdvice {

    GlobalErrorHandlingControllerAdvice(ErrorHandlingFacade errorHandlingFacade, ServletResponseFactory responseFactory) {
        super(errorHandlingFacade, responseFactory);
    }
}
