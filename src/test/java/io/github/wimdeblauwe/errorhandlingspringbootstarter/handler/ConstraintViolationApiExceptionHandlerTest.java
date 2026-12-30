package io.github.wimdeblauwe.errorhandlingspringbootstarter.handler;


import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingProperties;
import jakarta.validation.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hamcrest.Matchers;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.stereotype.Service;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest
@ContextConfiguration(classes = {
        ConstraintViolationApiExceptionHandlerTest.TestController.class,
        ConstraintViolationApiExceptionHandlerTest.TestParameterValidationController.class})
@Import(ConstraintViolationApiExceptionHandlerTest.TestService.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ConstraintViolationApiExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser
    void testConstraintViolationException() throws Exception {
        mockMvc.perform(post("/test/validation")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"value2\": \"\"}")
                                .with(csrf()))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("code").value("VALIDATION_FAILED"))
               .andExpect(jsonPath("message").value("Validation failed. Error count: 3"))
               .andExpect(jsonPath("fieldErrors", hasSize(2)))
               .andExpect(jsonPath("fieldErrors..code", allOf(hasItem("REQUIRED_NOT_NULL"), hasItem("INVALID_SIZE"))))
               .andExpect(jsonPath("fieldErrors..property", allOf(hasItem("value"), hasItem("value2"))))
               .andExpect(jsonPath("fieldErrors..message", allOf(hasItem("must not be null"), hasItem("size must be between 1 and 255"))))
               .andExpect(jsonPath("fieldErrors..rejectedValue", allOf(hasItem(Matchers.nullValue()), hasItem(""))))
               .andExpect(jsonPath("globalErrors", hasSize(1)))
               .andExpect(jsonPath("globalErrors..code", allOf(hasItem("ValuesEqual"))))
               .andExpect(jsonPath("globalErrors..message", allOf(hasItem("Values not equal"))))
        ;
    }

    @Test
    @WithMockUser
    void testConstraintViolationExceptionForParameter() throws Exception {
        mockMvc.perform(get("/test/validation/parameter-validation")
                                .param("page", "-1")
                                .with(csrf()))
               .andExpect(status().isBadRequest())
               .andDo(print())
               .andExpect(jsonPath("code").value("VALIDATION_FAILED"))
               .andExpect(jsonPath("message").value("Validation failed. Error count: 1"))
               .andExpect(jsonPath("fieldErrors").doesNotExist())
               .andExpect(jsonPath("globalErrors").doesNotExist())
               .andExpect(jsonPath("parameterErrors[0].code").value("VALUE_LESS_THAN_MIN"))
               .andExpect(jsonPath("parameterErrors[0].parameter").value("page"))
               .andExpect(jsonPath("parameterErrors[0].message").value("must be greater than or equal to 0"))
               .andExpect(jsonPath("parameterErrors[0].rejectedValue").value(-1))
        ;
    }

    @Test
    @WithMockUser
    void testErrorCodeOverride(@Autowired ErrorHandlingProperties properties) throws Exception {
        properties.getCodes().put("jakarta.validation.ConstraintViolationException", "VIOLATION_EXCEPTION");
        mockMvc.perform(post("/test/validation")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"value2\": \"\"}")
                                .with(csrf()))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("code").value("VIOLATION_EXCEPTION"))
               .andExpect(jsonPath("message").value("Validation failed. Error count: 3"))
               .andExpect(jsonPath("fieldErrors", hasSize(2)))
               .andExpect(jsonPath("fieldErrors..code", allOf(hasItem("REQUIRED_NOT_NULL"), hasItem("INVALID_SIZE"))))
               .andExpect(jsonPath("fieldErrors..property", allOf(hasItem("value"), hasItem("value2"))))
               .andExpect(jsonPath("fieldErrors..message", allOf(hasItem("must not be null"), hasItem("size must be between 1 and 255"))))
               .andExpect(jsonPath("fieldErrors..rejectedValue", allOf(hasItem(Matchers.nullValue()), hasItem(""))))
               .andExpect(jsonPath("globalErrors", hasSize(1)))
               .andExpect(jsonPath("globalErrors..code", allOf(hasItem("ValuesEqual"))))
               .andExpect(jsonPath("globalErrors..message", allOf(hasItem("Values not equal"))))
        ;
    }

    @Test
    @WithMockUser
    void testErrorMessageOverride(@Autowired ErrorHandlingProperties properties) throws Exception {
        properties.getMessages().put("jakarta.validation.ConstraintViolationException", "There was a validation failure.");
        mockMvc.perform(post("/test/validation")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"value2\": \"\"}")
                                .with(csrf()))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("code").value("VALIDATION_FAILED"))
               .andExpect(jsonPath("message").value("There was a validation failure."))
        ;
    }

    @Test
    @WithMockUser
    void testFieldErrorCodeOverride(@Autowired ErrorHandlingProperties properties) throws Exception {
        properties.getValidation().getCodes().put("NotNull", "NOT_NULL");
        mockMvc.perform(post("/test/validation")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"value2\": \"\"}")
                                .with(csrf()))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("code").value("VALIDATION_FAILED"))
               .andExpect(jsonPath("message").value("Validation failed. Error count: 3"))
               .andExpect(jsonPath("fieldErrors", hasSize(2)))
               .andExpect(jsonPath("fieldErrors..code", allOf(hasItem("NOT_NULL"), hasItem("INVALID_SIZE"))))
               .andExpect(jsonPath("fieldErrors..property", allOf(hasItem("value"), hasItem("value2"))))
               .andExpect(jsonPath("fieldErrors..message", allOf(hasItem("must not be null"), hasItem("size must be between 1 and 255"))))
               .andExpect(jsonPath("fieldErrors..rejectedValue", allOf(hasItem(Matchers.nullValue()), hasItem(""))))
               .andExpect(jsonPath("globalErrors", hasSize(1)))
               .andExpect(jsonPath("globalErrors..code", allOf(hasItem("ValuesEqual"))))
               .andExpect(jsonPath("globalErrors..message", allOf(hasItem("Values not equal"))))
        ;
    }

    @Test
    @WithMockUser
    void testFieldErrorCodeOverrideForSpecificField(@Autowired ErrorHandlingProperties properties) throws Exception {
        properties.getValidation().getCodes().put("doSomething.requestBody.value.NotNull", "VALUE_NOT_NULL");
        mockMvc.perform(post("/test/validation")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"value2\": \"\"}")
                                .with(csrf()))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("code").value("VALIDATION_FAILED"))
               .andExpect(jsonPath("message").value("Validation failed. Error count: 3"))
               .andExpect(jsonPath("fieldErrors", hasSize(2)))
               .andExpect(jsonPath("fieldErrors..code", allOf(hasItem("VALUE_NOT_NULL"), hasItem("INVALID_SIZE"))))
               .andExpect(jsonPath("fieldErrors..property", allOf(hasItem("value"), hasItem("value2"))))
               .andExpect(jsonPath("fieldErrors..message", allOf(hasItem("must not be null"), hasItem("size must be between 1 and 255"))))
               .andExpect(jsonPath("fieldErrors..rejectedValue", allOf(hasItem(Matchers.nullValue()), hasItem(""))))
               .andExpect(jsonPath("globalErrors", hasSize(1)))
               .andExpect(jsonPath("globalErrors..code", allOf(hasItem("ValuesEqual"))))
               .andExpect(jsonPath("globalErrors..message", allOf(hasItem("Values not equal"))))
        ;
    }

    @Test
    @WithMockUser
    void testFieldErrorMessageOverride(@Autowired ErrorHandlingProperties properties) throws Exception {
        properties.getValidation().getMessages().put("NotNull", "required not to be null");
        mockMvc.perform(post("/test/validation")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"value2\": \"\"}")
                                .with(csrf()))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("code").value("VALIDATION_FAILED"))
               .andExpect(jsonPath("message").value("Validation failed. Error count: 3"))
               .andExpect(jsonPath("fieldErrors", hasSize(2)))
               .andExpect(jsonPath("fieldErrors..code", allOf(hasItem("REQUIRED_NOT_NULL"), hasItem("INVALID_SIZE"))))
               .andExpect(jsonPath("fieldErrors..property", allOf(hasItem("value"), hasItem("value2"))))
               .andExpect(jsonPath("fieldErrors..message", allOf(hasItem("required not to be null"), hasItem("size must be between 1 and 255"))))
               .andExpect(jsonPath("fieldErrors..rejectedValue", allOf(hasItem(Matchers.nullValue()), hasItem(""))))
               .andExpect(jsonPath("globalErrors", hasSize(1)))
               .andExpect(jsonPath("globalErrors..code", allOf(hasItem("ValuesEqual"))))
               .andExpect(jsonPath("globalErrors..message", allOf(hasItem("Values not equal"))))
        ;
    }

    @Test
    @WithMockUser
    void testOverrideForSpecificFieldWithoutMethodAndArgument(@Autowired ErrorHandlingProperties properties) throws Exception {
        properties.getValidation().getCodes().put("value.NotNull", "VALUE_NOT_NULL");
        properties.getValidation().getCodes().put("value2.Size", "NOT_USED");
        properties.getValidation().getCodes().put("doSomething.requestBody.value2.Size", "MORE_SPECIFIC");
        properties.getValidation().getMessages().put("value.NotNull", "value is required");
        mockMvc.perform(post("/test/validation")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"value2\": \"\"}")
                                .with(csrf()))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("fieldErrors..code", containsInAnyOrder("VALUE_NOT_NULL", "MORE_SPECIFIC")))
               .andExpect(jsonPath("fieldErrors..message", hasItem("value is required")))
               .andExpect(jsonPath("globalErrors..code", contains("ValuesEqual")));
    }

    @Test
    @WithMockUser
    void testOverrideForSpecificNestedField(@Autowired ErrorHandlingProperties properties) throws Exception {
        properties.getValidation().getCodes().put("name.Size", "INVALID_NAME");
        properties.getValidation().getCodes().put("kids[0].name.Size", "INVALID_KID");
        mockMvc.perform(post("/test/list-validation")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("[{\"name\": \"\", \"kids\": [{\"name\": \"\"}]}]")
                                .with(csrf()))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("fieldErrors[0].path", equalTo("[0].kids[0].name")))
               .andExpect(jsonPath("fieldErrors[0].code", equalTo("INVALID_KID")))
               .andExpect(jsonPath("fieldErrors[1].path", equalTo("[0].name")))
               .andExpect(jsonPath("fieldErrors[1].code", equalTo("INVALID_NAME")));
    }

    @Test
    @WithMockUser
    void testOverrideForSpecificParameter(@Autowired ErrorHandlingProperties properties) throws Exception {
        properties.getValidation().getCodes().put("page.Min", "INVALID_PAGE");
        properties.getValidation().getMessages().put("page.Min", "There is no such page");
        mockMvc.perform(get("/test/validation/parameter-validation")
                                .param("page", "-1"))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("parameterErrors[0].code").value("INVALID_PAGE"))
               .andExpect(jsonPath("parameterErrors[0].message").value("There is no such page"));
    }

    @Test
    @WithMockUser
    void testFieldErrorMessageOverrideForSpecificField(@Autowired ErrorHandlingProperties properties) throws Exception {
        properties.getValidation().getMessages().put("doSomething.requestBody.value.NotNull", "value required not to be null");
        mockMvc.perform(post("/test/validation")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"value2\": \"\"}")
                                .with(csrf()))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("code").value("VALIDATION_FAILED"))
               .andExpect(jsonPath("message").value("Validation failed. Error count: 3"))
               .andExpect(jsonPath("fieldErrors", hasSize(2)))
               .andExpect(jsonPath("fieldErrors..code", allOf(hasItem("REQUIRED_NOT_NULL"), hasItem("INVALID_SIZE"))))
               .andExpect(jsonPath("fieldErrors..property", allOf(hasItem("value"), hasItem("value2"))))
               .andExpect(jsonPath("fieldErrors..message", allOf(hasItem("value required not to be null"), hasItem("size must be between 1 and 255"))))
               .andExpect(jsonPath("fieldErrors..rejectedValue", allOf(hasItem(Matchers.nullValue()), hasItem(""))))
               .andExpect(jsonPath("globalErrors", hasSize(1)))
               .andExpect(jsonPath("globalErrors..code", allOf(hasItem("ValuesEqual"))))
               .andExpect(jsonPath("globalErrors..message", allOf(hasItem("Values not equal"))))
        ;
    }

    @Test
    @WithMockUser
    void testGlobalErrorCodeOverride(@Autowired ErrorHandlingProperties properties) throws Exception {
        properties.getValidation().getCodes().put("ValuesEqual", "VALUES_EQUAL");
        mockMvc.perform(post("/test/validation")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"value2\": \"\"}")
                                .with(csrf()))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("code").value("VALIDATION_FAILED"))
               .andExpect(jsonPath("message").value("Validation failed. Error count: 3"))
               .andExpect(jsonPath("fieldErrors", hasSize(2)))
               .andExpect(jsonPath("fieldErrors..code", allOf(hasItem("REQUIRED_NOT_NULL"), hasItem("INVALID_SIZE"))))
               .andExpect(jsonPath("fieldErrors..property", allOf(hasItem("value"), hasItem("value2"))))
               .andExpect(jsonPath("fieldErrors..message", allOf(hasItem("must not be null"), hasItem("size must be between 1 and 255"))))
               .andExpect(jsonPath("fieldErrors..rejectedValue", allOf(hasItem(Matchers.nullValue()), hasItem(""))))
               .andExpect(jsonPath("globalErrors", hasSize(1)))
               .andExpect(jsonPath("globalErrors..code", allOf(hasItem("VALUES_EQUAL"))))
               .andExpect(jsonPath("globalErrors..message", allOf(hasItem("Values not equal"))))
        ;
    }

    @Test
    @WithMockUser
    void testGlobalErrorMessageOverride(@Autowired ErrorHandlingProperties properties) throws Exception {
        properties.getValidation().getMessages().put("ValuesEqual", "The values are unfortunately not equal.");
        mockMvc.perform(post("/test/validation")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"value2\": \"\"}")
                                .with(csrf()))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("code").value("VALIDATION_FAILED"))
               .andExpect(jsonPath("message").value("Validation failed. Error count: 3"))
               .andExpect(jsonPath("fieldErrors", hasSize(2)))
               .andExpect(jsonPath("fieldErrors..code", allOf(hasItem("REQUIRED_NOT_NULL"), hasItem("INVALID_SIZE"))))
               .andExpect(jsonPath("fieldErrors..property", allOf(hasItem("value"), hasItem("value2"))))
               .andExpect(jsonPath("fieldErrors..message", allOf(hasItem("must not be null"), hasItem("size must be between 1 and 255"))))
               .andExpect(jsonPath("fieldErrors..rejectedValue", allOf(hasItem(Matchers.nullValue()), hasItem(""))))
               .andExpect(jsonPath("globalErrors", hasSize(1)))
               .andExpect(jsonPath("globalErrors..code", allOf(hasItem("ValuesEqual"))))
               .andExpect(jsonPath("globalErrors..message", allOf(hasItem("The values are unfortunately not equal."))))
        ;
    }

    @Test
    @WithMockUser
    void testNestedPropertyPath(@Autowired ErrorHandlingProperties properties) throws Exception {
        mockMvc.perform(post("/test/person-validation")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"name\": \"\", \"kids\": [{\"name\": \"\"}]}")
                                .with(csrf()))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("code").value("VALIDATION_FAILED"))
               .andExpect(jsonPath("message").value("Validation failed. Error count: 2"))
               .andExpect(jsonPath("fieldErrors", hasSize(2)))
               .andExpect(jsonPath("fieldErrors[0].path", equalTo("kids[0].name")))
               .andExpect(jsonPath("fieldErrors[1].path", equalTo("name")))
        ;
    }

    @Test
    @WithMockUser
    void testNestedPropertyPathFromList(@Autowired ErrorHandlingProperties properties) throws Exception {
        mockMvc.perform(post("/test/list-validation")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("[" +
                                                 "{\"name\": \"Will Smith\", \"kids\": [{\"name\": \"Jaden Smith\"}]}," +
                                                 "{\"name\": \"\", \"kids\": [{\"name\": \"\"}]}]")
                                .with(csrf()))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("code").value("VALIDATION_FAILED"))
               .andExpect(jsonPath("message").value("Validation failed. Error count: 2"))
               .andExpect(jsonPath("fieldErrors", hasSize(2)))
               .andExpect(jsonPath("fieldErrors[0].path", equalTo("[1].kids[0].name")))
               .andExpect(jsonPath("fieldErrors[1].path", equalTo("[1].name")))
        ;
    }

    @Test
    @WithMockUser
    void testNestedPropertyPathFromSet(@Autowired ErrorHandlingProperties properties) throws Exception {
        mockMvc.perform(post("/test/set-validation")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("[" +
                                                 "{\"name\": \"Will Smith\", \"kids\": [{\"name\": \"Jaden Smith\"}]}," +
                                                 "{\"name\": \"\", \"kids\": [{\"name\": \"\"}]}]")
                                .with(csrf()))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("code").value("VALIDATION_FAILED"))
               .andExpect(jsonPath("message").value("Validation failed. Error count: 2"))
               .andExpect(jsonPath("fieldErrors", hasSize(2)))
               .andExpect(jsonPath("fieldErrors[0].path", equalTo("[].kids[0].name")))
               .andExpect(jsonPath("fieldErrors[1].path", equalTo("[].name")))
        ;
    }

    @Test
    @WithMockUser
    void testNestedPropertyPathFromMap(@Autowired ErrorHandlingProperties properties) throws Exception {
        mockMvc.perform(post("/test/map-validation")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{" +
                                                 "\"one\":" +
                                                 "{\"name\": \"Will Smith\", \"kids\": [{\"name\": \"Jaden Smith\"}]}," +
                                                 "\"two\":" +
                                                 "{\"name\": \"\", \"kids\": [{\"name\": \"\"}]}}")
                                .with(csrf()))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("code").value("VALIDATION_FAILED"))
               .andExpect(jsonPath("message").value("Validation failed. Error count: 2"))
               .andExpect(jsonPath("fieldErrors", hasSize(2)))
               .andExpect(jsonPath("fieldErrors[0].path", equalTo("[two].kids[0].name")))
               .andExpect(jsonPath("fieldErrors[1].path", equalTo("[two].name")))
        ;
    }

    @Test
    @WithMockUser
    void testNestedPropertyPathFromMultiNested(@Autowired ErrorHandlingProperties properties) throws Exception {
        mockMvc.perform(post("/test/multi-nested-validation")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"level1\": {\"level2\": {\"fieldAtLevel2\": \"\"}}}")
                                .with(csrf()))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("code").value("VALIDATION_FAILED"))
               .andExpect(jsonPath("message").value("Validation failed. Error count: 1"))
               .andExpect(jsonPath("fieldErrors", hasSize(1)))
               .andExpect(jsonPath("fieldErrors[0].property", equalTo("fieldAtLevel2")))
               .andExpect(jsonPath("fieldErrors[0].path", equalTo("level1.level2.fieldAtLevel2")))
        ;
    }

    @Test
    @WithMockUser
    void testDisableAddingPath(@Autowired ErrorHandlingProperties properties) throws Exception {
        properties.getResponse().setIncludePath(false);
        mockMvc.perform(post("/test/multi-nested-validation")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"level1\": {\"level2\": {\"fieldAtLevel2\": \"\"}}}")
                                .with(csrf()))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("code").value("VALIDATION_FAILED"))
               .andExpect(jsonPath("message").value("Validation failed. Error count: 1"))
               .andExpect(jsonPath("fieldErrors", hasSize(1)))
               .andExpect(jsonPath("fieldErrors[0].property", equalTo("fieldAtLevel2")))
               .andExpect(jsonPath("fieldErrors[0].path").doesNotHaveJsonPath())
        ;
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/test/return-value/controller-null",
            "/test/return-value/controller-invalid",
            "/test/return-value/service-invalid"})
    @WithMockUser
    void invalidReturnValueIsAnErrorOfTheServer(String path) throws Exception {
        mockMvc.perform(get(path))
               .andExpect(status().isInternalServerError())
               .andExpect(jsonPath("code").value("VALIDATION_FAILED"))
               .andExpect(jsonPath("message").value("Internal Server Error"))
               .andExpect(jsonPath("fieldErrors").doesNotExist())
               .andExpect(jsonPath("globalErrors").doesNotExist())
               .andExpect(jsonPath("parameterErrors").doesNotExist());
    }

    @Test
    @WithMockUser
    void configuredStatusIsUsedForAnInvalidReturnValue(@Autowired ErrorHandlingProperties properties) throws Exception {
        properties.getHttpStatuses().put("jakarta.validation.ConstraintViolationException", HttpStatus.BAD_GATEWAY);
        mockMvc.perform(get("/test/return-value/controller-invalid"))
               .andExpect(status().isBadGateway())
               .andExpect(jsonPath("fieldErrors").doesNotExist());
    }

    @Nested
    @TestPropertySource(properties = "error.handling.response.format=problem-detail")
    class ProblemDetailsFormatTests {
        @Test
        @WithMockUser
        void testConstraintViolationExceptionUsingProblemDetailFormat() throws Exception {
            mockMvc.perform(post("/test/validation")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("{\"value2\": \"\"}")
                                    .with(csrf()))
                   .andExpect(status().isBadRequest())
                   .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                   .andExpect(jsonPath("title").value("Bad Request"))
                   .andExpect(jsonPath("type").value("validation-failed"))
                   .andExpect(jsonPath("detail").value("Validation failed. Error count: 3"))
                   .andExpect(jsonPath("fieldErrors", hasSize(2)))
                   .andExpect(jsonPath("fieldErrors..code", allOf(hasItem("REQUIRED_NOT_NULL"), hasItem("INVALID_SIZE"))))
                   .andExpect(jsonPath("fieldErrors..property", allOf(hasItem("value"), hasItem("value2"))))
                   .andExpect(jsonPath("fieldErrors..message", allOf(hasItem("must not be null"), hasItem("size must be between 1 and 255"))))
                   .andExpect(jsonPath("fieldErrors..rejectedValue", allOf(hasItem(Matchers.nullValue()), hasItem(""))))
                   .andExpect(jsonPath("globalErrors", hasSize(1)))
                   .andExpect(jsonPath("globalErrors..code", allOf(hasItem("ValuesEqual"))))
                   .andExpect(jsonPath("globalErrors..message", allOf(hasItem("Values not equal"))))
            ;
        }
    }

    @RestController
    @RequestMapping
    public static class TestController {
        @Autowired
        private TestService service;

        @PostMapping("/test/validation")
        public void doPostWithoutValidation(@RequestBody TestRequestBody requestBody) {
            service.doSomething(requestBody);
        }

        @PostMapping("/test/person-validation")
        public void doPersonPostWithoutValidation(@RequestBody Person requestBody) {
            service.doSomethingWithPerson(requestBody);
        }

        @PostMapping("/test/list-validation")
        public void doListPostWithoutValidation(@RequestBody List<Person> requestBody) {
            service.doSomethingWithList(requestBody);
        }

        @PostMapping("/test/set-validation")
        public void doSetPostWithoutValidation(@RequestBody Set<Person> requestBody) {
            service.doSomethingWithSet(requestBody);
        }

        @PostMapping("/test/map-validation")
        public void doMapPostWithoutValidation(@RequestBody Map<String, Person> requestBody) {
            service.doSomethingWithMap(requestBody);
        }

        @PostMapping("/test/multi-nested-validation")
        public void doMultiNestedValidation(@RequestBody MultiNestedRequest request) {
            service.doSomethingWithMultiNested(request);
        }

        @GetMapping("/test/return-value/service-invalid")
        public Person getInvalidPersonOfService() {
            return service.getInvalidPerson();
        }
    }

    @RestController
    @RequestMapping
    @Validated
    public static class TestParameterValidationController {

        @GetMapping("/test/validation/parameter-validation")
        public void someGetMethod(@RequestParam("page") @Min(value = 0) int page) {

        }

        @NotNull
        @GetMapping("/test/return-value/controller-null")
        public @Nullable Person getNull() {
            return null;
        }

        @Valid
        @GetMapping("/test/return-value/controller-invalid")
        public Person getInvalidPerson() {
            return new Person("", List.of());
        }
    }

    @Service
    @Validated
    public static class TestService {
        void doSomething(@Valid TestRequestBody requestBody) {

        }

        void doSomethingWithPerson(@Valid Person requestBody) {

        }

        void doSomethingWithList(List<@Valid Person> requestBody) {

        }

        void doSomethingWithSet(Set<@Valid Person> requestBody) {

        }

        void doSomethingWithMap(Map<String, @Valid Person> requestBody) {

        }

        public void doSomethingWithMultiNested(@Valid MultiNestedRequest request) {

        }

        @Valid
        public Person getInvalidPerson() {
            return new Person("", List.of());
        }
    }

    public record Person(@Size(min = 1, max = 255) String name,
                         List<@Valid Person> kids) {
    }

    @ValuesEqual
    public record TestRequestBody(@NotNull String value,
                                  @NotNull @Size(min = 1, max = 255) String value2) {
    }


    @Target(ElementType.TYPE)
    @Retention(RetentionPolicy.RUNTIME)
    @Constraint(validatedBy = ValuesEqualValidator.class)
    public @interface ValuesEqual {
        String message() default "Values not equal";

        Class<?>[] groups() default {};

        Class<? extends Payload>[] payload() default {};

    }

    public static class ValuesEqualValidator implements ConstraintValidator<ValuesEqual, TestRequestBody> {

        @Override
        public boolean isValid(TestRequestBody requestBody,
                               ConstraintValidatorContext context) {
            return Objects.equals(requestBody.value(), requestBody.value2());
        }
    }

    public record MultiNestedRequest(@Valid MultiNestedLevel1 level1) {
    }

    public record MultiNestedLevel1(@Valid MultiNestedLevel2 level2) {
    }

    public record MultiNestedLevel2(@NotBlank String fieldAtLevel2) {
    }
}
