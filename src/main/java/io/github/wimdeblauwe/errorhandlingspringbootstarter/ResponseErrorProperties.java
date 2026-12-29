package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.util.ReflectionUtils;
import org.springframework.util.StringUtils;

import java.beans.BeanInfo;
import java.beans.IntrospectionException;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Reads the values of the fields and methods of an exception that have a {@link ResponseErrorProperty} annotation.
 */
public final class ResponseErrorProperties {
    private static final Logger LOGGER = LoggerFactory.getLogger(ResponseErrorProperties.class);

    private ResponseErrorProperties() {
    }

    /**
     * Returns the extra properties for the response, by name.
     */
    public static Map<String, @Nullable Object> of(Throwable exception) {
        Map<String, @Nullable Object> result = new LinkedHashMap<>();
        addMethodResults(exception, result);
        addFieldValues(exception, result);
        return result;
    }

    private static void addFieldValues(Throwable exception, Map<String, @Nullable Object> result) {
        ReflectionUtils.doWithFields(exception.getClass(), field -> {
            if (field.isAnnotationPresent(ResponseErrorProperty.class)) {
                try {
                    field.setAccessible(true);
                    Object value = field.get(exception);
                    if (value != null || field.getAnnotation(ResponseErrorProperty.class).includeIfNull()) {
                        result.put(getPropertyName(field), value);
                    }
                } catch (IllegalAccessException e) {
                    LOGGER.error(String.format("Unable to use field result of field %s.%s", exception.getClass().getName(), field.getName()));
                }
            }
        });
    }

    private static void addMethodResults(Throwable exception, Map<String, @Nullable Object> result) {
        Class<? extends Throwable> exceptionClass = exception.getClass();
        ReflectionUtils.doWithMethods(exceptionClass, method -> {
            if (method.isAnnotationPresent(ResponseErrorProperty.class)
                    && method.getReturnType() != Void.TYPE
                    && method.getParameterCount() == 0) {
                try {
                    method.setAccessible(true);

                    Object value = method.invoke(exception);
                    if (value != null || method.getAnnotation(ResponseErrorProperty.class).includeIfNull()) {
                        result.put(getPropertyName(exceptionClass, method),
                                   value);
                    }
                } catch (IllegalAccessException | InvocationTargetException e) {
                    LOGGER.error(String.format("Unable to use method result of method %s.%s", exceptionClass.getName(), method.getName()));
                }
            }
        });
    }

    private static String getPropertyName(Field field) {
        ResponseErrorProperty annotation = AnnotationUtils.getAnnotation(field, ResponseErrorProperty.class);
        if (StringUtils.hasText(Objects.requireNonNull(annotation).value())) {
            return annotation.value();
        }

        return field.getName();
    }

    private static String getPropertyName(Class<? extends Throwable> exceptionClass, Method method) {
        ResponseErrorProperty annotation = AnnotationUtils.getAnnotation(method, ResponseErrorProperty.class);

        if (StringUtils.hasText(Objects.requireNonNull(annotation).value())) {
            return annotation.value();
        }

        try {
            BeanInfo beanInfo = Introspector.getBeanInfo(exceptionClass);
            PropertyDescriptor[] propertyDescriptors = beanInfo.getPropertyDescriptors();
            for (PropertyDescriptor propertyDescriptor : propertyDescriptors) {
                if (method.equals(propertyDescriptor.getReadMethod())) {
                    return propertyDescriptor.getName();
                }
            }
        } catch (IntrospectionException e) {
            //ignore
        }

        return method.getName();
    }
}
