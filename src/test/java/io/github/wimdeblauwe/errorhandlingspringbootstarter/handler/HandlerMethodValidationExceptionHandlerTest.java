package io.github.wimdeblauwe.errorhandlingspringbootstarter.handler;

import io.github.wimdeblauwe.errorhandlingspringbootstarter.ErrorHandlingProperties;
import jakarta.validation.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockPart;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.lang.annotation.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@WebMvcTest
@ContextConfiguration(classes = {
        HandlerMethodValidationExceptionHandlerTest.TestController.class})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class HandlerMethodValidationExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @WithMockUser
    void testHandlerMethodViolationException() throws Exception {
        mockMvc.perform(multipart("/test/update-event")
                                .part(new MockPart("eventRequest", null, "{}".getBytes(StandardCharsets.UTF_8), MediaType.APPLICATION_JSON))
                                .part(new MockPart("file", "file.jpg", new byte[0], MediaType.IMAGE_JPEG))
                                .with(request -> {
                                    request.setMethod(HttpMethod.PUT.name());
                                    return request;
                                })
                                .with(csrf()))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("code").value("VALIDATION_FAILED"))
               .andExpect(jsonPath("message").value("There was a validation failure."))
               .andExpect(jsonPath("fieldErrors", hasSize(1)))
               .andExpect(jsonPath("fieldErrors..code", allOf(hasItem("REQUIRED_NOT_NULL"))))
               .andExpect(jsonPath("fieldErrors..property", allOf(hasItem("dateTime"))))
               .andExpect(jsonPath("fieldErrors..message", allOf(hasItem("must not be null"))))
               .andExpect(jsonPath("fieldErrors..rejectedValue", allOf(hasItem(nullValue()))))
               .andExpect(jsonPath("parameterErrors", hasSize(1)))
               .andExpect(jsonPath("parameterErrors..code", allOf(hasItem("ValidFileType"))))
               .andExpect(jsonPath("parameterErrors..message", allOf(hasItem(""))))
               .andExpect(jsonPath("parameterErrors..parameter", allOf(hasItem("file"))))
               .andExpect(jsonPath("parameterErrors..rejectedValue", allOf(hasItem(nullValue()))))
        ;
    }

    @Test
    @WithMockUser
    void testHandlerMethodViolationException_customValidationAnnotationOverride(@Autowired ErrorHandlingProperties properties) throws Exception {
        properties.getValidation().getCodes().put("ValidFileType", "INVALID_FILE_TYPE");
        properties.getValidation().getMessages().put("ValidFileType", "The file type is invalid. Only text/plain and application/pdf allowed.");
        mockMvc.perform(multipart("/test/update-event")
                                .part(new MockPart("eventRequest", null, "{}".getBytes(StandardCharsets.UTF_8), MediaType.APPLICATION_JSON))
                                .part(new MockPart("file", "file.jpg", new byte[0], MediaType.IMAGE_JPEG))
                                .with(request -> {
                                    request.setMethod(HttpMethod.PUT.name());
                                    return request;
                                })
                                .with(csrf()))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("code").value("VALIDATION_FAILED"))
               .andExpect(jsonPath("message").value("There was a validation failure."))
               .andExpect(jsonPath("fieldErrors", hasSize(1)))
               .andExpect(jsonPath("fieldErrors..code", allOf(hasItem("REQUIRED_NOT_NULL"))))
               .andExpect(jsonPath("fieldErrors..property", allOf(hasItem("dateTime"))))
               .andExpect(jsonPath("fieldErrors..message", allOf(hasItem("must not be null"))))
               .andExpect(jsonPath("fieldErrors..rejectedValue", allOf(hasItem(nullValue()))))
               .andExpect(jsonPath("parameterErrors", hasSize(1)))
               .andExpect(jsonPath("parameterErrors..code", allOf(hasItem("INVALID_FILE_TYPE"))))
               .andExpect(jsonPath("parameterErrors..message", allOf(hasItem("The file type is invalid. Only text/plain and application/pdf allowed."))))
        ;
    }

    @Test
    @WithMockUser
    void testOverrideForSpecificFieldAndParameter(@Autowired ErrorHandlingProperties properties) throws Exception {
        properties.getValidation().getCodes().put("dateTime.NotNull", "DATE_REQUIRED");
        properties.getValidation().getMessages().put("dateTime.NotNull", "The date is required");
        properties.getValidation().getCodes().put("file.ValidFileType", "INVALID_FILE_TYPE");
        properties.getValidation().getMessages().put("file.ValidFileType", "The file type is invalid");
        mockMvc.perform(multipart("/test/update-event")
                                .part(new MockPart("eventRequest", null, "{}".getBytes(StandardCharsets.UTF_8), MediaType.APPLICATION_JSON))
                                .part(new MockPart("file", "file.jpg", new byte[0], MediaType.IMAGE_JPEG))
                                .with(request -> {
                                    request.setMethod(HttpMethod.PUT.name());
                                    return request;
                                })
                                .with(csrf()))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("fieldErrors[0].code").value("DATE_REQUIRED"))
               .andExpect(jsonPath("fieldErrors[0].message").value("The date is required"))
               .andExpect(jsonPath("parameterErrors[0].code").value("INVALID_FILE_TYPE"))
               .andExpect(jsonPath("parameterErrors[0].message").value("The file type is invalid"));
    }

    @Test
    @WithMockUser
    void testRequestParameters() throws Exception {
        mockMvc.perform(get("/test/users").param("page", "-1").param("ids", "1", "2", "3"))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("globalErrors").doesNotExist())
               .andExpect(jsonPath("parameterErrors", hasSize(2)))
               .andExpect(jsonPath("parameterErrors[0].code").value("VALUE_LESS_THAN_MIN"))
               .andExpect(jsonPath("parameterErrors[0].message").value("must be greater than or equal to 0"))
               .andExpect(jsonPath("parameterErrors[0].parameter").value("page"))
               .andExpect(jsonPath("parameterErrors[0].rejectedValue").value(-1))
               .andExpect(jsonPath("parameterErrors[1].code").value("INVALID_SIZE"))
               .andExpect(jsonPath("parameterErrors[1].parameter").value("ids"))
               .andExpect(jsonPath("parameterErrors[1].rejectedValue", hasSize(3)));
    }

    @Test
    @WithMockUser
    void testOverrideForRequestParameter(@Autowired ErrorHandlingProperties properties) throws Exception {
        properties.getValidation().getCodes().put("page.Min", "PAGE_TOO_LOW");
        properties.getValidation().getMessages().put("page.Min", "The first page is 0");
        mockMvc.perform(get("/test/users").param("page", "-1").param("ids", "1"))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("parameterErrors", hasSize(1)))
               .andExpect(jsonPath("parameterErrors[0].code").value("PAGE_TOO_LOW"))
               .andExpect(jsonPath("parameterErrors[0].message").value("The first page is 0"));
    }

    @RestController
    @RequestMapping
    static class TestController {

        @GetMapping("/test/users")
        public void getUsers(@Min(0) @RequestParam int page, @Size(max = 2) @RequestParam List<Integer> ids) {

        }

        @PutMapping("/test/update-event")
        public void updateEvent(
                @Valid @RequestPart EventRequest eventRequest,
                @Valid @ValidFileType @RequestPart MultipartFile file) {

        }
    }

    record EventRequest(@NotNull LocalDateTime dateTime) {
    }

    @Documented
    @Constraint(validatedBy = MultiPartFileValidator.class)
    @Target(ElementType.PARAMETER)
    @Retention(RetentionPolicy.RUNTIME)
    @interface ValidFileType {

        // Default list of allowed file types
        String[] value() default {
                MediaType.TEXT_PLAIN_VALUE,
                MediaType.APPLICATION_PDF_VALUE
        };

        String message() default "";

        Class<?>[] groups() default {};

        Class<? extends Payload>[] payload() default {};
    }

    static class MultiPartFileValidator implements ConstraintValidator<ValidFileType, MultipartFile> {

        @Nullable
        private List<String> allowed;

        @Override
        public void initialize(ValidFileType constraintAnnotation) {
            allowed = List.of(constraintAnnotation.value());
        }

        @Override
        public boolean isValid(MultipartFile file, ConstraintValidatorContext context) {
            return file == null || (allowed != null && allowed.contains(file.getContentType()));
        }
    }
}
