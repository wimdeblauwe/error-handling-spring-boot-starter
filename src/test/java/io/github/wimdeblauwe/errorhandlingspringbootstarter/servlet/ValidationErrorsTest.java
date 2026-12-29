package io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiErrorResponse;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiFieldError;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ApiGlobalError;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingFacade;
import jakarta.validation.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraintvalidation.SupportedValidationTarget;
import jakarta.validation.constraintvalidation.ValidationTarget;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.validation.beanvalidation.MethodValidationAdapter;
import org.springframework.validation.method.MethodValidationResult;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.reflect.Method;
import java.util.function.Consumer;

import static io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorContexts.contextOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Uses only the auto-configuration, and exceptions with the real result of a validator.
 */
class ValidationErrorsTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class, ServletErrorHandlingConfiguration.class));

    @Test
    void errorsOfSeveralParametersTogetherAreGlobalErrors() throws NoSuchMethodException {
        Method method = Reports.class.getMethod("find", int.class, int.class);
        Object[] arguments = {5, 1};
        MethodValidationResult result = new MethodValidationAdapter().validateArguments(new Reports(), method, null, arguments, new Class<?>[0]);
        Consumer<ApiErrorResponse> assertion = response -> assertThat(response.getGlobalErrors())
                .singleElement().usingRecursiveComparison().isEqualTo(new ApiGlobalError("INVALID_RANGE", "from must be before to"));

        handle(new HandlerMethodValidationException(result), assertion);
        withValidator(validator -> handle(
                new ConstraintViolationException(validator.forExecutables().validateParameters(new Reports(), method, arguments)), assertion));
    }

    @Test
    void pathOfAViolationOutsideAMethodIsComplete() {
        withValidator(validator -> handle(
                new ConstraintViolationException(validator.validate(new Customer("", new Address("")))),
                response -> assertThat(response.getFieldErrors()).extracting(ApiFieldError::getProperty, ApiFieldError::getPath)
                                                                 .containsExactly(tuple("city", "address.city"), tuple("name", "name"))));
    }

    record Customer(@NotBlank String name, @Valid Address address) {
    }

    record Address(@NotBlank String city) {
    }

    private void handle(Exception exception, Consumer<ApiErrorResponse> assertion) {
        contextRunner.withPropertyValues("error.handling.validation.codes.ValidRange=INVALID_RANGE")
                     .run(context -> assertion.accept(context.getBean(ErrorHandlingFacade.class).handle(contextOf(exception))));
    }

    private static void withValidator(Consumer<Validator> action) {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            action.accept(factory.getValidator());
        }
    }

    public static class Reports {
        @ValidRange
        public void find(int from, int to) {
            // Only the annotations matter
        }
    }

    @Constraint(validatedBy = ValidRangeValidator.class)
    @Retention(RetentionPolicy.RUNTIME)
    public @interface ValidRange {
        String message() default "from must be before to";

        Class<?>[] groups() default {};

        Class<? extends Payload>[] payload() default {};
    }

    @SupportedValidationTarget(ValidationTarget.PARAMETERS)
    public static class ValidRangeValidator implements ConstraintValidator<ValidRange, Object[]> {
        @Override
        public boolean isValid(Object[] parameters, ConstraintValidatorContext context) {
            return (int) parameters[0] < (int) parameters[1];
        }
    }
}
