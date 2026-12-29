package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.springframework.boot.context.properties.source.ConfigurationProperty;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Thrown at startup when the application uses properties of version 5 that no longer exist.
 */
class RemovedPropertiesException extends RuntimeException {

    RemovedPropertiesException(List<Problem> problems) {
        super("The configuration contains properties that error-handling-spring-boot-starter does not support anymore:\n\n"
                      + problems.stream().map(Problem::describe).distinct().collect(Collectors.joining("\n")));
    }

    /**
     * @param property the property as the application configured it
     * @param advice   how to configure the same thing now
     */
    record Problem(ConfigurationProperty property, String advice) {

        private String describe() {
            String origin = property.getOrigin() != null ? " (" + property.getOrigin() + ")" : "";
            return "    %s=%s%s%n        %s".formatted(RemovedProperty.format(property.getName()), property.getValue(), origin, advice);
        }
    }
}
