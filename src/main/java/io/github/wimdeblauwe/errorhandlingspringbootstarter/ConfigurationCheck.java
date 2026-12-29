package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.boot.context.properties.source.*;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.PropertySource;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Stops the application when it still uses properties of version 5, because Spring Boot ignores unknown properties.
 * <p>
 * This is a {@link BeanFactoryPostProcessor} because it has to run before the properties are bound. A value that no
 * longer exists would give a less helpful error there. It runs after {@code spring-boot-properties-migrator}, which
 * does its work before the beans are created.
 */
class ConfigurationCheck implements BeanFactoryPostProcessor {
    /**
     * The migrator adds the new properties in a property source with this prefix and the name of the original one.
     */
    private static final String MIGRATOR_PREFIX = "migrate-";

    private final ConfigurableEnvironment environment;

    ConfigurationCheck(ConfigurableEnvironment environment) {
        this.environment = environment;
    }

    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) {
        List<RemovedPropertiesException.Problem> problems = new ArrayList<>();
        for (ConfigurationPropertySource source : ConfigurationPropertySources.from(environment.getPropertySources())) {
            if (!getName(source).startsWith(MIGRATOR_PREFIX)) {
                RemovedProperty.ALL.forEach(removedProperty -> checkRemovedProperty(removedProperty, source, problems));
                checkDefaultCodeStrategy(source, problems);
            }
        }
        if (!problems.isEmpty()) {
            throw new RemovedPropertiesException(problems);
        }
    }

    private void checkRemovedProperty(RemovedProperty removedProperty, ConfigurationPropertySource source,
                                      List<RemovedPropertiesException.Problem> problems) {
        find(removedProperty, source).forEach((name, property) -> {
            Object value = property.getValue();
            if (removedProperty.hasRemovedValue(value) || !isMigrated(removedProperty.newName(name), source)) {
                problems.add(new RemovedPropertiesException.Problem(property, removedProperty.advice(name, value)));
            }
        });
    }

    /**
     * Finds the users that changed the name of the property, but not its value.
     */
    private static void checkDefaultCodeStrategy(ConfigurationPropertySource source, List<RemovedPropertiesException.Problem> problems) {
        ConfigurationProperty property = source.getConfigurationProperty(RemovedProperty.DEFAULT_CODE_STRATEGY);
        if (property != null && RemovedProperty.isFullQualifiedName(property.getValue())) {
            problems.add(new RemovedPropertiesException.Problem(property, RemovedProperty.fullyQualifiedNameAdvice()));
        }
    }

    private static Map<ConfigurationPropertyName, ConfigurationProperty> find(RemovedProperty removedProperty, ConfigurationPropertySource source) {
        Map<ConfigurationPropertyName, ConfigurationProperty> result = new LinkedHashMap<>();
        // Also needed when the source can list its names, because an environment variable can have several notations
        put(result, removedProperty.name(), source);
        if (source instanceof IterableConfigurationPropertySource iterableSource) {
            iterableSource.stream()
                          .filter(removedProperty::matches)
                          .forEach(name -> put(result, name, source));
        }
        return result;
    }

    private static void put(Map<ConfigurationPropertyName, ConfigurationProperty> result, ConfigurationPropertyName name, ConfigurationPropertySource source) {
        ConfigurationProperty property = source.getConfigurationProperty(name);
        if (property != null) {
            result.putIfAbsent(name, property);
        }
    }

    private boolean isMigrated(ConfigurationPropertyName newName, ConfigurationPropertySource source) {
        PropertySource<?> migrated = environment.getPropertySources().get(MIGRATOR_PREFIX + getName(source));
        ConfigurationPropertySource migratedSource = migrated != null ? ConfigurationPropertySource.from(migrated) : null;
        return migratedSource != null && migratedSource.getConfigurationProperty(newName) != null;
    }

    private static String getName(ConfigurationPropertySource source) {
        Object underlyingSource = source.getUnderlyingSource();
        return underlyingSource instanceof PropertySource<?> propertySource ? propertySource.getName() : String.valueOf(underlyingSource);
    }
}
