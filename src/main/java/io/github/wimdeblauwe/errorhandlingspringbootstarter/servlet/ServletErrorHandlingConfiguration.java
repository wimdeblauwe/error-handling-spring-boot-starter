package io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.*;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.handler.MissingRequestValueExceptionHandler;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorCodeMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorMessageMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.HttpStatusMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.security.ServletSecurityErrorHandlingConfiguration;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.Ordered;
import tools.jackson.databind.ObjectMapper;

@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableConfigurationProperties(ErrorHandlingProperties.class)
@ConditionalOnProperty(value = "error.handling.enabled", matchIfMissing = true)
@Import({ValidationErrorHandlingConfiguration.class,
        SpringSecurityErrorHandlingConfiguration.class,
        ServletSecurityErrorHandlingConfiguration.class,
        SpringOrmErrorHandlingConfiguration.class})
public class ServletErrorHandlingConfiguration extends AbstractErrorHandlingConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public MissingRequestValueExceptionHandler missingRequestValueExceptionHandler(HttpStatusMapper httpStatusMapper,
                                                                                   ErrorCodeMapper errorCodeMapper,
                                                                                   ErrorMessageMapper errorMessageMapper) {
        return new MissingRequestValueExceptionHandler(httpStatusMapper,
                                                       errorCodeMapper,
                                                       errorMessageMapper);
    }

    // The return type is the subclass, because Spring looks for the @ControllerAdvice annotation on that
    @Bean
    @ConditionalOnMissingBean(ErrorHandlingControllerAdvice.class)
    @ConditionalOnProperty(value = "error.handling.servlet.scope", havingValue = "all")
    GlobalErrorHandlingControllerAdvice globalErrorHandlingControllerAdvice(ErrorHandlingFacade errorHandlingFacade,
                                                                            ServletResponseFactory responseEntityFactory) {
        return new GlobalErrorHandlingControllerAdvice(errorHandlingFacade, responseEntityFactory);
    }

    @Bean
    @ConditionalOnMissingBean
    public ErrorHandlingControllerAdvice errorHandlingControllerAdvice(ErrorHandlingFacade errorHandlingFacade,
                                                                       ServletResponseFactory responseEntityFactory) {
        return new ErrorHandlingControllerAdvice(errorHandlingFacade, responseEntityFactory);
    }

    @Bean
    @ConditionalOnMissingBean
    public ServletResponseFactory responseEntityFactory(ErrorHandlingProperties properties,
                                                        ProblemDetailFactory problemDetailFactory) {
        return switch (properties.getResponse().getFormat()) {
            case STANDARD -> new ServletDefaultResponseFactory();
            case PROBLEM_DETAIL -> new ServletProblemDetailResponseFactory(problemDetailFactory);
        };
    }

    @Bean
    @ConditionalOnMissingBean
    public ProblemDetailFactory problemDetailFactory(ErrorHandlingProperties errorHandlingProperties) {
        return new ProblemDetailFactory(errorHandlingProperties);
    }

    @Bean
    @ConditionalOnMissingBean
    @Lazy // Applications that don't use it might not have an ObjectMapper bean
    public ServletErrorHandler servletErrorHandler(ErrorHandlingFacade errorHandlingFacade,
                                                   ServletResponseFactory responseEntityFactory,
                                                   ObjectMapper objectMapper) {
        return new ServletErrorHandler(errorHandlingFacade, responseEntityFactory, objectMapper);
    }

    @Bean
    @ConditionalOnProperty("error.handling.servlet.handle-filter-exceptions")
    public FilterChainExceptionHandlerFilter filterChainExceptionHandlerFilter(ServletErrorHandler servletErrorHandler) {
        return new FilterChainExceptionHandlerFilter(servletErrorHandler);
    }

    @Bean
    @ConditionalOnProperty("error.handling.servlet.handle-filter-exceptions")
    public FilterRegistrationBean<FilterChainExceptionHandlerFilter> filterChainExceptionHandlerFilterFilterRegistrationBean(FilterChainExceptionHandlerFilter filterChainExceptionHandlerFilter) {
        FilterRegistrationBean<FilterChainExceptionHandlerFilter> registrationBean = new FilterRegistrationBean<>();
        registrationBean.setFilter(filterChainExceptionHandlerFilter);
        registrationBean.addUrlPatterns("/*");
        registrationBean.setOrder(Ordered.HIGHEST_PRECEDENCE);

        return registrationBean;
    }
}
