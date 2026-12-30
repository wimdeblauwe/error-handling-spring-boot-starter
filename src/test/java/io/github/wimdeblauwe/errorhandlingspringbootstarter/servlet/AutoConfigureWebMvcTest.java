package io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.test.autoconfigure.OverrideAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.autoconfigure.DispatcherServletAutoConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureWebMvc;
import org.springframework.context.ApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks that a custom test slice that uses {@link AutoConfigureWebMvc} without MockMvc has the library active.
 */
@SpringBootTest
@OverrideAutoConfiguration(enabled = false)
@AutoConfigureWebMvc
@ImportAutoConfiguration(DispatcherServletAutoConfiguration.class)
class AutoConfigureWebMvcTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void libraryIsActive() {
        assertThat(applicationContext.getBeansOfType(ErrorHandlingControllerAdvice.class)).hasSize(1);
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class TestApplication {

    }
}
