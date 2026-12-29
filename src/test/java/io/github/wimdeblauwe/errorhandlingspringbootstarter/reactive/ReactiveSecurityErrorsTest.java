package io.github.wimdeblauwe.errorhandlingspringbootstarter.reactive;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.http.codec.autoconfigure.CodecsAutoConfiguration;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.ReactiveWebApplicationContextRunner;
import org.springframework.boot.webflux.autoconfigure.WebFluxAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.userdetails.MapReactiveUserDetailsService;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.util.function.Consumer;

/**
 * Checks that the configuration from the docs is enough for WebFlux: the entry point and the access denied handler
 * pass the exception on, and the library handles it.
 */
class ReactiveSecurityErrorsTest {

    private final ReactiveWebApplicationContextRunner contextRunner = new ReactiveWebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class,
                                                     CodecsAutoConfiguration.class,
                                                     WebFluxAutoConfiguration.class,
                                                     ReactiveErrorHandlingConfiguration.class))
            .withUserConfiguration(SecurityConfiguration.class);

    @Test
    void requestWithoutUser() {
        run(client -> client.get().uri("/users")
                            .exchange()
                            .expectStatus().isUnauthorized()
                            .expectBody()
                            .jsonPath("$.code").isEqualTo("AUTH_CREDENTIALS_NOT_FOUND")
                            .jsonPath("$.message").isEqualTo("Not Authenticated"));
    }

    @Test
    void requestWithWrongPassword() {
        run(client -> client.get().uri("/users")
                            .headers(headers -> headers.setBasicAuth("user", "wrong"))
                            .exchange()
                            .expectStatus().isUnauthorized()
                            .expectBody()
                            .jsonPath("$.code").isEqualTo("BAD_CREDENTIALS"));
    }

    @Test
    void requestWithoutTheRequiredRole() {
        run(client -> client.get().uri("/admin")
                            .headers(headers -> headers.setBasicAuth("user", "password"))
                            .exchange()
                            .expectStatus().isForbidden()
                            .expectBody()
                            .jsonPath("$.code").isEqualTo("ACCESS_DENIED"));
    }

    @Test
    void requestWithoutCsrfToken() {
        run(client -> client.post().uri("/users")
                            .exchange()
                            .expectStatus().isForbidden()
                            .expectBody()
                            .jsonPath("$.code").isEqualTo("CSRF"));
    }

    private void run(Consumer<WebTestClient> test) {
        contextRunner.run(context -> test.accept(WebTestClient.bindToApplicationContext(context).build()));
    }

    @Configuration(proxyBeanMethods = false)
    @EnableWebFluxSecurity
    static class SecurityConfiguration {

        @Bean
        SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
            return http.authorizeExchange(customizer -> customizer
                               .pathMatchers("/admin").hasRole("ADMIN")
                               .anyExchange().authenticated())
                       .httpBasic(customizer -> customizer
                               .authenticationEntryPoint((exchange, exception) -> Mono.error(exception)))
                       .csrf(customizer -> customizer
                               .accessDeniedHandler((exchange, exception) -> Mono.error(exception)))
                       .exceptionHandling(customizer -> customizer
                               .authenticationEntryPoint((exchange, exception) -> Mono.error(exception))
                               .accessDeniedHandler((exchange, exception) -> Mono.error(exception)))
                       .build();
        }

        @Bean
        MapReactiveUserDetailsService userDetailsService() {
            return new MapReactiveUserDetailsService(User.withUsername("user").password("{noop}password").roles("USER").build());
        }
    }
}
