package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
class ProblemDetailFactoryTest {

    private final ErrorHandlingProperties properties = new ErrorHandlingProperties();
    private final ProblemDetailFactory factory = new ProblemDetailFactory(properties);
    private ApiErrorResponse errorResponse;

    @BeforeEach
    void setUp() {
        errorResponse = new ApiErrorResponse(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Validation failed");
    }

    @Test
    void nothingIsLogged(CapturedOutput output) {
        factory.build(errorResponse);

        assertThat(output.getAll()).isEmpty();
    }
}
