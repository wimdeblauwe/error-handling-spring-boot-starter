package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.logging.LogLevel;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@ConfigurationProperties("error.handling")
@Component
public class ErrorHandlingProperties {
    /**
     * Whether the library handles exceptions.
     */
    private boolean enabled = true;

    private JsonFieldNames jsonFieldNames = new JsonFieldNames();

    /**
     * How exceptions are logged.
     */
    private ExceptionLogging exceptionLogging = ExceptionLogging.MESSAGE_ONLY;

    /**
     * Exception classes that are always logged with a stack trace.
     */
    private List<Class<? extends Throwable>> fullStacktraceClasses = new ArrayList<>();

    /**
     * HTTP statuses that are always logged with a stack trace, such as 500, 50x or 5xx.
     */
    private List<String> fullStacktraceHttpStatuses = new ArrayList<>();

    /**
     * Log level by HTTP status, such as 500, 50x or 5xx.
     */
    private Map<String, LogLevel> logLevels = new HashMap<>();

    /**
     * How the code in the response is derived from the name of the exception class, for exceptions without a
     * configured code.
     */
    private DefaultCodeStrategy defaultCodeStrategy = DefaultCodeStrategy.ALL_CAPS;

    /**
     * Whether the response contains the HTTP status.
     */
    private boolean httpStatusInJsonResponse = false;

    /**
     * HTTP status by exception class. The key is the fully qualified name of the class.
     */
    private Map<String, HttpStatus> httpStatuses = new HashMap<>();

    /**
     * Code by exception class. The key is the fully qualified name of the class, or the name of a validation
     * annotation.
     */
    private Map<String, String> codes = new HashMap<>();

    /**
     * Message by exception class. The key is the fully qualified name of the class, or the name of a validation
     * annotation.
     */
    private Map<String, String> messages = new HashMap<>();

    /**
     * Whether field errors contain the path of the field.
     */
    private boolean addPathToError = true;

    /**
     * Whether the settings for an exception class also apply to its subclasses. The most specific class wins.
     */
    private boolean matchSuperclasses = false;

    /**
     * Whether responses use the Problem Detail format of RFC 9457.
     */
    private boolean useProblemDetailFormat = false;

    /**
     * Prefix of the type in Problem Detail responses, usually a URL.
     */
    private String problemDetailTypePrefix = "";

    /**
     * Whether the type in Problem Detail responses is in kebab-case.
     */
    private boolean problemDetailConvertToKebabCase = true;

    private Servlet servlet = new Servlet();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public JsonFieldNames getJsonFieldNames() {
        return jsonFieldNames;
    }

    public void setJsonFieldNames(JsonFieldNames jsonFieldNames) {
        this.jsonFieldNames = jsonFieldNames;
    }

    public ExceptionLogging getExceptionLogging() {
        return exceptionLogging;
    }

    public void setExceptionLogging(ExceptionLogging exceptionLogging) {
        this.exceptionLogging = exceptionLogging;
    }

    public List<Class<? extends Throwable>> getFullStacktraceClasses() {
        return fullStacktraceClasses;
    }

    public void setFullStacktraceClasses(List<Class<? extends Throwable>> fullStacktraceClasses) {
        this.fullStacktraceClasses = fullStacktraceClasses;
    }

    public List<String> getFullStacktraceHttpStatuses() {
        return fullStacktraceHttpStatuses;
    }

    public void setFullStacktraceHttpStatuses(List<String> fullStacktraceHttpStatuses) {
        this.fullStacktraceHttpStatuses = fullStacktraceHttpStatuses;
    }

    public Map<String, LogLevel> getLogLevels() {
        return logLevels;
    }

    public void setLogLevels(Map<String, LogLevel> logLevels) {
        this.logLevels = logLevels;
    }

    public DefaultCodeStrategy getDefaultCodeStrategy() {
        return defaultCodeStrategy;
    }

    public void setDefaultCodeStrategy(DefaultCodeStrategy defaultCodeStrategy) {
        this.defaultCodeStrategy = defaultCodeStrategy;
    }

    public boolean isHttpStatusInJsonResponse() {
        return httpStatusInJsonResponse;
    }

    public void setHttpStatusInJsonResponse(boolean httpStatusInJsonResponse) {
        this.httpStatusInJsonResponse = httpStatusInJsonResponse;
    }

    public Map<String, HttpStatus> getHttpStatuses() {
        return httpStatuses;
    }

    public void setHttpStatuses(Map<String, HttpStatus> httpStatuses) {
        this.httpStatuses = httpStatuses;
    }

    public Map<String, String> getCodes() {
        return codes;
    }

    public void setCodes(Map<String, String> codes) {
        this.codes = codes;
    }

    public Map<String, String> getMessages() {
        return messages;
    }

    public void setMessages(Map<String, String> messages) {
        this.messages = messages;
    }

    public boolean isMatchSuperclasses() {
        return matchSuperclasses;
    }

    public void setMatchSuperclasses(boolean matchSuperclasses) {
        this.matchSuperclasses = matchSuperclasses;
    }

    public boolean isAddPathToError() {
        return addPathToError;
    }

    public void setAddPathToError(boolean addPathToError) {
        this.addPathToError = addPathToError;
    }

    public Servlet getServlet() {
        return servlet;
    }

    public void setServlet(Servlet servlet) {
        this.servlet = servlet;
    }

    public boolean isUseProblemDetailFormat() {
        return useProblemDetailFormat;
    }

    public void setUseProblemDetailFormat(boolean useProblemDetailFormat) {
        this.useProblemDetailFormat = useProblemDetailFormat;
    }

    public String getProblemDetailTypePrefix() {
        return problemDetailTypePrefix;
    }

    public void setProblemDetailTypePrefix(String problemDetailTypePrefix) {
        this.problemDetailTypePrefix = problemDetailTypePrefix;
    }

    public boolean isProblemDetailConvertToKebabCase() {
        return problemDetailConvertToKebabCase;
    }

    public void setProblemDetailConvertToKebabCase(boolean problemDetailConvertToKebabCase) {
        this.problemDetailConvertToKebabCase = problemDetailConvertToKebabCase;
    }

    public enum ExceptionLogging {
        NO_LOGGING,
        MESSAGE_ONLY,
        WITH_STACKTRACE
    }

    public enum DefaultCodeStrategy {
        /**
         * The name of the class with its package, such as com.example.UserNotFoundException.
         */
        FULLY_QUALIFIED_NAME,
        /**
         * The name of the class in capitals without the Exception suffix, such as USER_NOT_FOUND.
         */
        ALL_CAPS
    }

    public static class Servlet {
        /**
         * Whether exceptions from servlet filters are handled too.
         */
        private boolean handleFilterExceptions = false;

        public boolean isHandleFilterExceptions() {
            return handleFilterExceptions;
        }

        public void setHandleFilterExceptions(boolean handleFilterExceptions) {
            this.handleFilterExceptions = handleFilterExceptions;
        }
    }

    public static class JsonFieldNames {
        /**
         * Name of the field with the error code.
         */
        private String code = "code";
        /**
         * Name of the field with the message.
         */
        private String message = "message";
        /**
         * Name of the field with the list of field errors.
         */
        private String fieldErrors = "fieldErrors";
        /**
         * Name of the field with the list of global errors.
         */
        private String globalErrors = "globalErrors";
        /**
         * Name of the field with the list of parameter errors.
         */
        private String parameterErrors = "parameterErrors";

        public String getCode() {
            return code;
        }

        public void setCode(String code) {
            this.code = code;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }

        public String getFieldErrors() {
            return fieldErrors;
        }

        public void setFieldErrors(String fieldErrors) {
            this.fieldErrors = fieldErrors;
        }

        public String getGlobalErrors() {
            return globalErrors;
        }

        public void setGlobalErrors(String globalErrors) {
            this.globalErrors = globalErrors;
        }

        public String getParameterErrors() {
            return parameterErrors;
        }

        public void setParameterErrors(String parameterErrors) {
            this.parameterErrors = parameterErrors;
        }
    }
}
