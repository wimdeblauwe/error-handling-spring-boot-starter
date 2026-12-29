package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.handler.BindApiExceptionHandler;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.handler.HandlerMethodValidationExceptionHandler;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.handler.HttpMessageNotReadableApiExceptionHandler;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.handler.TypeMismatchApiExceptionHandler;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorCodeMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.ErrorMessageMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.HttpResponseStatusFromExceptionMapper;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper.HttpStatusMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.ConfigurableEnvironment;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

public abstract class AbstractErrorHandlingConfiguration {
    private static final Logger LOGGER = LoggerFactory.getLogger(AbstractErrorHandlingConfiguration.class);

    @Bean
    static ConfigurationCheck errorHandlingConfigurationCheck(ConfigurableEnvironment environment) {
        return new ConfigurationCheck(environment);
    }

    @Bean
    @ConditionalOnMissingBean
    public ErrorHandlingFacade errorHandlingFacade(List<ApiExceptionHandler> handlers,
                                                   FallbackApiExceptionHandler fallbackHandler,
                                                   HttpStatusMapper httpStatusMapper,
                                                   ErrorHandlingProperties properties,
                                                   List<LoggingServiceFilter> loggingServiceFilters,
                                                   List<ApiErrorResponseCustomizer> responseCustomizers,
                                                   List<ExceptionReporter> reporters) {
        LOGGER.info("Error Handling Spring Boot Starter active with {} handlers", handlers.size());
        LOGGER.debug("Handlers: {}", handlers);

        return new DefaultErrorHandlingFacade(handlers,
                                              fallbackHandler,
                                              httpStatusMapper,
                                              new LoggingService(properties, loggingServiceFilters),
                                              responseCustomizers,
                                              reporters);
    }

    @Bean
    @ConditionalOnMissingBean
    public HttpStatusMapper httpStatusMapper(ErrorHandlingProperties properties,
                                             List<HttpResponseStatusFromExceptionMapper> httpResponseStatusFromExceptionMapperList) {
        return new HttpStatusMapper(properties, httpResponseStatusFromExceptionMapperList);
    }

    @Bean
    @ConditionalOnMissingBean
    public ErrorCodeMapper errorCodeMapper(ErrorHandlingProperties properties) {
        return new ErrorCodeMapper(properties);
    }

    @Bean
    @ConditionalOnMissingBean
    public ErrorMessageMapper errorMessageMapper(ErrorHandlingProperties properties) {
        return new ErrorMessageMapper(properties);
    }

    @Bean
    @ConditionalOnMissingBean
    public FallbackApiExceptionHandler defaultHandler(HttpStatusMapper httpStatusMapper,
                                                      ErrorCodeMapper errorCodeMapper,
                                                      ErrorMessageMapper errorMessageMapper) {
        return new DefaultFallbackApiExceptionHandler(httpStatusMapper,
                                                      errorCodeMapper,
                                                      errorMessageMapper);
    }

    @Bean
    @ConditionalOnMissingBean
    public TypeMismatchApiExceptionHandler typeMismatchApiExceptionHandler(ErrorHandlingProperties properties,
                                                                           HttpStatusMapper httpStatusMapper,
                                                                           ErrorCodeMapper errorCodeMapper,
                                                                           ErrorMessageMapper errorMessageMapper) {
        return new TypeMismatchApiExceptionHandler(properties, httpStatusMapper, errorCodeMapper, errorMessageMapper);
    }

    @Bean
    @ConditionalOnMissingBean
    public HttpMessageNotReadableApiExceptionHandler httpMessageNotReadableApiExceptionHandler(ErrorHandlingProperties properties,
                                                                                               HttpStatusMapper httpStatusMapper,
                                                                                               ErrorCodeMapper errorCodeMapper,
                                                                                               ErrorMessageMapper errorMessageMapper) {
        return new HttpMessageNotReadableApiExceptionHandler(properties, httpStatusMapper, errorCodeMapper, errorMessageMapper);
    }

    @Bean
    @ConditionalOnMissingBean
    public BindApiExceptionHandler bindApiExceptionHandler(ErrorHandlingProperties properties,
                                                           HttpStatusMapper httpStatusMapper,
                                                           ErrorCodeMapper errorCodeMapper,
                                                           ErrorMessageMapper errorMessageMapper) {
        return new BindApiExceptionHandler(properties, httpStatusMapper, errorCodeMapper, errorMessageMapper);
    }

    @Bean
    @ConditionalOnMissingBean
    public HandlerMethodValidationExceptionHandler handlerMethodValidationExceptionHandler(HttpStatusMapper httpStatusMapper,
                                                                                           ErrorCodeMapper errorCodeMapper,
                                                                                           ErrorMessageMapper errorMessageMapper) {
        return new HandlerMethodValidationExceptionHandler(httpStatusMapper, errorCodeMapper, errorMessageMapper);
    }

    @Bean
    @ConditionalOnMissingBean
    public ApiErrorResponseSerializer apiErrorResponseSerializer(ErrorHandlingProperties properties) {
        return new ApiErrorResponseSerializer(properties);
    }

    @Bean
    static RemoteErrorReader remoteErrorReader(ErrorHandlingProperties properties,
                                               ApiErrorResponseDeserializer deserializer,
                                               ObjectProvider<JsonMapper> jsonMapper) {
        return new RemoteErrorReader(properties, deserializer, jsonMapper.getIfUnique());
    }

    @Bean
    static RemoteErrorApiExceptionHandler remoteErrorApiExceptionHandler(RemoteErrorReader reader,
                                                                         List<RemoteErrorCustomizer> customizers) {
        return new RemoteErrorApiExceptionHandler(reader, customizers);
    }

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE) // So the customizers of the application can change or remove it
    static IncludeRemoteErrorCustomizer includeRemoteErrorCustomizer(ErrorHandlingProperties properties, RemoteErrorReader reader) {
        return new IncludeRemoteErrorCustomizer(properties, reader);
    }

    @Bean
    @ConditionalOnMissingBean
    public ApiErrorResponseDeserializer apiErrorResponseDeserializer(ErrorHandlingProperties properties) {
        return new ApiErrorResponseDeserializer(properties);
    }
}
