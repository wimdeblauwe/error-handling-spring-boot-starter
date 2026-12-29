package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.reactive.ReactiveErrorHandlingConfiguration;
import io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet.ServletErrorHandlingConfiguration;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.http.codec.autoconfigure.CodecsAutoConfiguration;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.test.context.runner.ReactiveWebApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.tomcat.autoconfigure.servlet.TomcatServletWebServerAutoConfiguration;
import org.springframework.boot.webflux.autoconfigure.WebFluxAutoConfiguration;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.SystemEnvironmentPropertySource;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.*;

/**
 * Uses only the auto-configuration, like an application does.
 */
@ExtendWith(OutputCaptureExtension.class)
class ConfigurationCheckTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class, ServletErrorHandlingConfiguration.class));

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            search-super-class-hierarchy=true      | match-superclasses=true
            searchSuperClassHierarchy=true         | match-superclasses=true
            handle-filter-chain-exceptions=true    | servlet.handle-filter-exceptions=true
            default-error-code-strategy=ALL_CAPS   | default-code-strategy=ALL_CAPS
            exception-logging=NO_LOGGING           | logging.detail=none
            exception-logging=message-only         | logging.detail=message
            exception-logging=with_stacktrace      | logging.detail=stacktrace
            full-stacktrace-classes[0]=com.Ex      | logging.detail-by-exception.com.Ex=stacktrace
            full-stacktrace-http-statuses=5xx, 403 | logging.detail-by-http-status.5xx=stacktrace and error.handling.logging.detail-by-http-status.403=stacktrace
            log-levels.4xx=WARN                    | logging.level-by-http-status.4xx=WARN
            http-status-in-json-response=true      | response.include-status=true
            add-path-to-error=false                | response.include-path=false
            json-field-names.code=kode             | response.field-names.code=kode
            jsonFieldNames.parameterErrors=params  | response.field-names.parameter-errors=params
            use-problem-detail-format=true         | response.format=problem-detail
            use-problem-detail-format=false        | response.format=standard
            problem-detail-type-prefix=x           | response.problem-detail.type-prefix=x
            problem-detail-convert-to-kebab-case=x | response.problem-detail.kebab-case-type=x
            codes.NotNull=X                        | validation.codes.NotNull=X
            codes[NotNull]=X                       | validation.codes[NotNull]=X
            codes.password.Pattern=X               | validation.codes.password.Pattern=X
            codes[kids[0].name.Size]=X             | validation.codes[kids[0].name.Size]=X
            messages.ValidCustomer=Not valid       | validation.messages.ValidCustomer=Not valid
            messages.save.customer.name.Size=X     | validation.messages.save.customer.name.Size=X
            """)
    void stopsOnRemovedProperty(String removed, String replacement) {
        contextRunner.withPropertyValues("error.handling." + removed)
                     .run(context -> assertThat(context).getFailure()
                                                        .isInstanceOf(RemovedPropertiesException.class)
                                                        .hasMessageContaining("Use error.handling." + replacement));
    }

    @Test
    void showsTheRemovedPropertyAsItIsConfigured() {
        contextRunner.withPropertyValues("error.handling.codes.password.NotNull=X")
                     .run(context -> assertThat(context).getFailure().hasMessageContaining("    error.handling.codes.password.NotNull=X"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"java.lang.IllegalStateException", "[java.lang.IllegalStateException]", "java.lang.Throwable",
            "com.example.MissingException", "com.example.MissingError", "jakarta.validation.constraints.NotNull"})
    void acceptsClassNamesInCodesAndMessages(String name) {
        String separator = name.startsWith("[") ? "" : ".";
        contextRunner.withPropertyValues("error.handling.codes" + separator + name + "=X", "error.handling.messages" + separator + name + "=X")
                     .run(context -> assertThat(context).hasNotFailed());
    }

    @Test
    void reportsAllRemovedPropertiesAtOnce() {
        contextRunner.withPropertyValues("error.handling.search-super-class-hierarchy=true", "error.handling.handle-filter-chain-exceptions=true")
                     .run(context -> assertThat(context).getFailure()
                                                        .hasMessageContaining("match-superclasses")
                                                        .hasMessageContaining("handle-filter-exceptions"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"http-statuses.com.example.OldException=NOT_FOUND", "codes.com.example.OldException=X",
            "messages.com.example.OldException=X", "logging.detail-by-exception.com.example.OldException=none",
            "logging.level-by-exception.com.example.OldException=warn"})
    void warnsAboutUnknownExceptionClass(String property, CapturedOutput output) {
        contextRunner.withPropertyValues("error.handling." + property)
                     .run(context -> assertThat(context).hasNotFailed());

        assertThat(output).contains("WARN").containsOnlyOnce("error.handling." + property)
                          .contains("has no effect: the class com.example.OldException does not exist");
    }

    @Test
    void warnsAboutClassThatIsNotAnException(CapturedOutput output) {
        contextRunner.withPropertyValues("error.handling.codes.jakarta.validation.constraints.NotNull=X")
                     .run(context -> assertThat(context).hasNotFailed());

        assertThat(output).contains("has no effect: jakarta.validation.constraints.NotNull is not an exception");
    }

    @Test
    void warnsAboutNestedClassWithTheWrongName(CapturedOutput output) {
        String name = NestedException.class.getName();
        contextRunner.withPropertyValues("error.handling.codes." + NestedException.class.getCanonicalName() + "=X")
                     .run(context -> assertThat(context).hasNotFailed());

        assertThat(output).contains("has no effect: the name of the class is " + name + ". Use error.handling.codes[" + name + "]");
    }

    @Test
    void warnsAboutNestedClassWithoutSquareBrackets(CapturedOutput output) {
        contextRunner.withPropertyValues("error.handling.codes." + NestedException.class.getName() + "=X")
                     .run(context -> assertThat(context.getBean(ErrorHandlingProperties.class).getCodes())
                             .containsOnlyKeys(NestedException.class.getName().replace("$", "")));

        assertThat(output).contains("The name of a nested class needs square brackets, such as error.handling.codes[com.example.Outer$Inner]");
    }

    @Test
    void doesNotWarnAboutExistingExceptionClasses(CapturedOutput output) {
        contextRunner.withPropertyValues("error.handling.http-statuses.java.lang.IllegalStateException=CONFLICT",
                                         "error.handling.codes[" + NestedException.class.getName() + "]=NESTED",
                                         "error.handling.validation.codes.NotNull=X",
                                         "error.handling.logging.level-by-http-status.4xx=warn")
                     .run(context -> assertThat(context.getBean(ErrorHandlingProperties.class).getCodes()).containsKey(NestedException.class.getName()));

        assertThat(output).doesNotContain("has no effect");
    }

    static class NestedException extends RuntimeException {
    }

    @Test
    void stopsOnRemovedPropertyInWebFlux() {
        new ReactiveWebApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class, CodecsAutoConfiguration.class,
                                                         WebFluxAutoConfiguration.class, ReactiveErrorHandlingConfiguration.class))
                .withPropertyValues("error.handling.search-super-class-hierarchy=true")
                .run(context -> assertThat(context).getFailure().isInstanceOf(RemovedPropertiesException.class));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ERROR_HANDLING_SEARCHSUPERCLASSHIERARCHY", "ERROR_HANDLING_SEARCH_SUPER_CLASS_HIERARCHY"})
    void stopsOnRemovedPropertyInEnvironmentVariable(String name) {
        contextRunner.withInitializer(context -> context.getEnvironment().getPropertySources().addFirst(
                             new SystemEnvironmentPropertySource("test-systemEnvironment", Map.of(name, "true"))))
                     .run(context -> assertThat(context).getFailure().hasMessageContaining("error.handling.match-superclasses"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"default-error-code-strategy=FULL_QUALIFIED_NAME",
            "default-error-code-strategy=full-qualified-name",
            "default-code-strategy=FULL_QUALIFIED_NAME"})
    void explainsThatFullBecameFully(String property) {
        contextRunner.withPropertyValues("error.handling." + property)
                     .run(context -> assertThat(context).getFailure()
                                                        .isInstanceOf(RemovedPropertiesException.class)
                                                        .hasMessageContaining("error.handling.default-code-strategy=FULLY_QUALIFIED_NAME")
                                                        .hasMessageContaining("it starts with FULLY now, not with FULL"));
    }

    @Test
    void doesNothingWhenTheLibraryIsDisabled() {
        contextRunner.withPropertyValues("error.handling.enabled=false", "error.handling.search-super-class-hierarchy=true")
                     .run(context -> assertThat(context).hasNotFailed());
    }

    @Test
    void migratorKeepsRenamedPropertiesWorking() {
        try (ConfigurableApplicationContext context = runWithMigrator("--error.handling.search-super-class-hierarchy=true",
                                                                      "--error.handling.handle-filter-chain-exceptions=true",
                                                                      "--error.handling.log-levels.4xx=WARN",
                                                                      "--error.handling.json-field-names.code=kode",
                                                                      "--error.handling.http-status-in-json-response=true",
                                                                      "--error.handling.default-error-code-strategy=ALL_CAPS")) {
            ErrorHandlingProperties properties = context.getBean(ErrorHandlingProperties.class);
            assertThat(properties.isMatchSuperclasses()).isTrue();
            assertThat(properties.getServlet().isHandleFilterExceptions()).isTrue();
            assertThat(properties.getResponse().getFieldNames().getCode()).isEqualTo("kode");
            assertThat(properties.getResponse().isIncludeStatus()).isTrue();
            assertThat(properties.getLogging().getLevelByHttpStatus()).containsExactly(entry("4xx", LogLevel.WARN));
            assertThat(context.containsBean("filterChainExceptionHandlerFilter")).isTrue();
        }
    }

    @Test
    void migratorCanNotReplaceOtherProperties() {
        assertThatThrownBy(() -> runWithMigrator("--error.handling.exception-logging=NO_LOGGING", "--error.handling.log-levels.4xx=WARN"))
                .isInstanceOf(RemovedPropertiesException.class)
                .hasMessageContaining("Use error.handling.logging.detail=none")
                .hasMessageNotContaining("level-by-http-status");
    }

    @Test
    void migratorCanNotChangeTheValue(CapturedOutput output) {
        assertThatThrownBy(() -> runWithMigrator("--error.handling.default-error-code-strategy=FULL_QUALIFIED_NAME"))
                .isInstanceOf(RemovedPropertiesException.class);

        // Printed by the failure analyzer
        assertThat(output).contains("APPLICATION FAILED TO START",
                                    "Use error.handling.default-code-strategy=FULLY_QUALIFIED_NAME",
                                    "Update your configuration as described above.",
                                    "/current/migrate-to-6/");
    }

    @Test
    void linksTheMigrationGuideOfTheSameVersion() {
        assertThat(RemovedPropertiesFailureAnalyzer.getMigrationGuideUrl("6.0.0-rc.1"))
                .isEqualTo("https://wimdeblauwe.github.io/error-handling-spring-boot-starter/6.0.0-rc.1/migrate-to-6/");
    }

    /**
     * The migrator is only active in a real application, not in a context runner.
     */
    private static ConfigurableApplicationContext runWithMigrator(String... args) {
        SpringApplication application = new SpringApplication(TestApplication.class);
        application.setWebApplicationType(WebApplicationType.SERVLET);
        return application.run(Stream.concat(Stream.of("--server.port=0"), Stream.of(args)).toArray(String[]::new));
    }

    @Configuration
    @ImportAutoConfiguration({TomcatServletWebServerAutoConfiguration.class, JacksonAutoConfiguration.class, ServletErrorHandlingConfiguration.class})
    static class TestApplication {
    }

    @Test
    void metadataMatchesTheCheck() throws IOException {
        Map<String, String> replacements = readMetadata().stream()
                                                         .filter(property -> property.deprecation() != null)
                                                         .collect(Collectors.toMap(MetadataProperty::name, property -> String.valueOf(property.deprecation().replacement())));

        assertThat(replacements).isEqualTo(RemovedProperty.ALL.stream().collect(Collectors.toMap(property -> property.name().toString(),
                                                                                                 property -> property.replacement().toString())));
    }

    @Test
    void allPropertiesHaveADescription() throws IOException {
        assertThat(readMetadata()).isNotEmpty()
                                  .allSatisfy(property -> assertThat(property.description()).as(property.name()).isNotBlank());
    }

    private static List<MetadataProperty> readMetadata() throws IOException {
        for (URL url : Collections.list(ConfigurationCheckTest.class.getClassLoader().getResources("META-INF/spring-configuration-metadata.json"))) {
            try (InputStream inputStream = url.openStream()) {
                List<MetadataProperty> properties = new JsonMapper().readValue(inputStream, Metadata.class).properties();
                if (properties.stream().anyMatch(property -> property.name().startsWith("error.handling."))) {
                    return properties;
                }
            }
        }
        throw new IllegalStateException("No metadata found");
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Metadata(List<MetadataProperty> properties) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record MetadataProperty(String name, @Nullable String description, @Nullable Deprecation deprecation) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Deprecation(@Nullable String replacement) {
    }
}
