package io.github.wimdeblauwe.errorhandlingspringbootstarter.mapper;

import java.util.Set;

/**
 * Recognizes the exceptions of the HTTP clients of Spring.
 */
final class RemoteCalls {
    /**
     * The packages of <code>RestClient</code> and <code>WebClient</code>. The classes are not referenced, because
     * WebFlux might not be on the classpath.
     */
    private static final Set<String> CLIENT_PACKAGES = Set.of(
            "org.springframework.web.client",
            "org.springframework.web.reactive.function.client");

    private RemoteCalls() {
    }

    /**
     * Whether a call to another service failed, with or without a response. It is false for a subclass that is not from
     * Spring, because the application chose the name and the message of that one.
     */
    static boolean isFailedCall(Throwable exception) {
        return CLIENT_PACKAGES.contains(exception.getClass().getPackageName());
    }
}
