package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.boot.context.properties.source.*;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.PropertySource;
import org.springframework.util.ClassUtils;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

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

    private static final ConfigurationPropertyName ROOT = ConfigurationPropertyName.of("error.handling");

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
                checkValidationKeys("codes", source, beanFactory.getBeanClassLoader(), problems);
                checkValidationKeys("messages", source, beanFactory.getBeanClassLoader(), problems);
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
            if (!removedProperty.isOnlyRenamed(value) || !isMigrated(removedProperty.newName(name), source)) {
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

    /**
     * Finds the validation annotations in the codes and messages of exceptions. They have their own properties since
     * version 6.
     */
    private static void checkValidationKeys(String map, ConfigurationPropertySource source, @Nullable ClassLoader classLoader,
                                            List<RemovedPropertiesException.Problem> problems) {
        ConfigurationPropertyName oldName = ROOT.append(map);
        RemovedProperty validationKeys = new RemovedProperty(oldName, ROOT.append("validation").append(map), null);
        if (source instanceof IterableConfigurationPropertySource iterableSource) {
            iterableSource.stream()
                          .filter(oldName::isAncestorOf)
                          .filter(name -> isValidationKey(getMapKey(oldName, name), classLoader))
                          .forEach(name -> {
                              ConfigurationProperty property = source.getConfigurationProperty(name);
                              if (property != null) {
                                  problems.add(new RemovedPropertiesException.Problem(property, validationKeys.advice(name, property.getValue())));
                              }
                          });
        }
    }

    /**
     * Whether the key can only be the name of a validation annotation, with or without a field. The name of an exception
     * class that does not exist is not a reason to stop, because the class can be in an optional dependency.
     */
    private static boolean isValidationKey(String key, @Nullable ClassLoader classLoader) {
        String lowerCaseKey = key.toLowerCase(Locale.ROOT);
        return !lowerCaseKey.endsWith("exception") && !lowerCaseKey.endsWith("error") && findClass(key, classLoader) == null;
    }

    @Nullable
    private static Class<?> findClass(String name, @Nullable ClassLoader classLoader) {
        try {
            return ClassUtils.forName(name, classLoader);
        } catch (ClassNotFoundException | LinkageError e) {
            return null;
        }
    }

    /**
     * Returns the key in the same way as Spring Boot does when it binds a map.
     */
    private static String getMapKey(ConfigurationPropertyName map, ConfigurationPropertyName name) {
        return IntStream.range(map.getNumberOfElements(), name.getNumberOfElements())
                        .mapToObj(index -> name.getElement(index, ConfigurationPropertyName.Form.ORIGINAL))
                        .collect(Collectors.joining("."));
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
