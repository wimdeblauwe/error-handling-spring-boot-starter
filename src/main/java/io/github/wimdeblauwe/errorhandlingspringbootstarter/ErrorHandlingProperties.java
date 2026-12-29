package io.github.wimdeblauwe.errorhandlingspringbootstarter;

import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.logging.LogLevel;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@ConfigurationProperties("error.handling")
@Component
public class ErrorHandlingProperties {
    /**
     * Whether the library handles exceptions.
     */
    private boolean enabled = true;

    /**
     * How the code in the response is derived from the name of the exception class, for exceptions without a
     * configured code.
     */
    private DefaultCodeStrategy defaultCodeStrategy = DefaultCodeStrategy.ALL_CAPS;

    /**
     * HTTP status by exception class. The key is the fully qualified name of the class.
     */
    private Map<String, HttpStatus> httpStatuses = new HashMap<>();

    /**
     * Code by exception class. The key is the fully qualified name of the class.
     */
    private Map<String, String> codes = new HashMap<>();

    /**
     * Message by exception class. The key is the fully qualified name of the class.
     */
    private Map<String, String> messages = new HashMap<>();

    /**
     * Whether the settings and annotations of an exception class also apply to its subclasses. The most specific class
     * wins.
     */
    private boolean matchSuperclasses = true;

    private Validation validation = new Validation();

    private Logging logging = new Logging();

    private Response response = new Response();

    private Servlet servlet = new Servlet();

    private RemoteCalls remoteCalls = new RemoteCalls();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public DefaultCodeStrategy getDefaultCodeStrategy() {
        return defaultCodeStrategy;
    }

    public void setDefaultCodeStrategy(DefaultCodeStrategy defaultCodeStrategy) {
        this.defaultCodeStrategy = defaultCodeStrategy;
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

    public Validation getValidation() {
        return validation;
    }

    public void setValidation(Validation validation) {
        this.validation = validation;
    }

    public Logging getLogging() {
        return logging;
    }

    public void setLogging(Logging logging) {
        this.logging = logging;
    }

    public Response getResponse() {
        return response;
    }

    public void setResponse(Response response) {
        this.response = response;
    }

    public Servlet getServlet() {
        return servlet;
    }

    public void setServlet(Servlet servlet) {
        this.servlet = servlet;
    }

    public RemoteCalls getRemoteCalls() {
        return remoteCalls;
    }

    public void setRemoteCalls(RemoteCalls remoteCalls) {
        this.remoteCalls = remoteCalls;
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

    public static class Validation {
        /**
         * Code by validation annotation. The key is the name of the annotation such as NotBlank, or a field and an
         * annotation such as password.Pattern.
         */
        private Map<String, String> codes = new HashMap<>();

        /**
         * Message by validation annotation. The key is the name of the annotation such as NotBlank, or a field and an
         * annotation such as password.Pattern.
         */
        private Map<String, String> messages = new HashMap<>();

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
    }

    public enum LogDetail {
        /**
         * Log the message and the stack trace.
         */
        STACKTRACE,
        /**
         * Log one line with the message.
         */
        MESSAGE,
        /**
         * Log nothing.
         */
        NONE
    }

    public static class Logging {
        /**
         * How much to log for an exception. When not set, it is the stack trace for a 5xx status and one line for all others.
         */
        @Nullable
        private LogDetail detail;

        /**
         * How much to log by HTTP status. The key is a status such as 404, or a range such as 40x or 4xx. Wins over
         * logging.detail.
         */
        private Map<String, LogDetail> detailByHttpStatus = new HashMap<>();

        /**
         * How much to log by exception class. The key is the fully qualified name of the class. Wins over
         * logging.detail-by-http-status.
         */
        private Map<String, LogDetail> detailByException = new HashMap<>();

        /**
         * The log level. When not set, it is ERROR for a 5xx status and WARN for all others.
         */
        @Nullable
        private LogLevel level;

        /**
         * Log level by HTTP status. The key is a status such as 404, or a range such as 40x or 4xx. Wins over
         * logging.level.
         */
        private Map<String, LogLevel> levelByHttpStatus = new HashMap<>();

        /**
         * Log level by exception class. The key is the fully qualified name of the class. Wins over
         * logging.level-by-http-status.
         */
        private Map<String, LogLevel> levelByException = new HashMap<>();

        /**
         * Whether the logging contains the rejected values of validation errors. They can be passwords or personal data. A
         * stack trace can contain them too, whatever this property is.
         */
        private boolean includeRejectedValue = false;

        public boolean isIncludeRejectedValue() {
            return includeRejectedValue;
        }

        public void setIncludeRejectedValue(boolean includeRejectedValue) {
            this.includeRejectedValue = includeRejectedValue;
        }

        @Nullable
        public LogDetail getDetail() {
            return detail;
        }

        public void setDetail(@Nullable LogDetail detail) {
            this.detail = detail;
        }

        public Map<String, LogDetail> getDetailByHttpStatus() {
            return detailByHttpStatus;
        }

        public void setDetailByHttpStatus(Map<String, LogDetail> detailByHttpStatus) {
            this.detailByHttpStatus = detailByHttpStatus;
        }

        public Map<String, LogDetail> getDetailByException() {
            return detailByException;
        }

        public void setDetailByException(Map<String, LogDetail> detailByException) {
            this.detailByException = detailByException;
        }

        @Nullable
        public LogLevel getLevel() {
            return level;
        }

        public void setLevel(@Nullable LogLevel level) {
            this.level = level;
        }

        public Map<String, LogLevel> getLevelByHttpStatus() {
            return levelByHttpStatus;
        }

        public void setLevelByHttpStatus(Map<String, LogLevel> levelByHttpStatus) {
            this.levelByHttpStatus = levelByHttpStatus;
        }

        public Map<String, LogLevel> getLevelByException() {
            return levelByException;
        }

        public void setLevelByException(Map<String, LogLevel> levelByException) {
            this.levelByException = levelByException;
        }
    }

    public enum Scope {
        /**
         * Only exceptions from a REST controller.
         */
        REST_CONTROLLERS,
        /**
         * All exceptions in Spring MVC, also those from other controllers and those that never reach a controller.
         */
        ALL
    }

    public static class Servlet {
        /**
         * Which exceptions are handled. By default, only those from a REST controller. Use all if the application has no
         * HTML pages, to also handle an unknown URL or an unsupported method.
         */
        private Scope scope = Scope.REST_CONTROLLERS;

        /**
         * Whether exceptions from servlet filters are handled too.
         */
        private boolean handleFilterExceptions = false;

        /**
         * Whether requests that Spring Security rejects before they reach a controller get a response of this library.
         */
        private boolean handleSecurityExceptions = false;

        public Scope getScope() {
            return scope;
        }

        public void setScope(Scope scope) {
            this.scope = scope;
        }

        public boolean isHandleFilterExceptions() {
            return handleFilterExceptions;
        }

        public void setHandleFilterExceptions(boolean handleFilterExceptions) {
            this.handleFilterExceptions = handleFilterExceptions;
        }

        public boolean isHandleSecurityExceptions() {
            return handleSecurityExceptions;
        }

        public void setHandleSecurityExceptions(boolean handleSecurityExceptions) {
            this.handleSecurityExceptions = handleSecurityExceptions;
        }
    }

    public enum ResponseFormat {
        /**
         * The format of this library, with a code and a message.
         */
        STANDARD,
        /**
         * The Problem Detail format of RFC 9457.
         */
        PROBLEM_DETAIL
    }

    public enum IncludeMessage {
        /**
         * Always use the message of the exception.
         */
        ALWAYS,
        /**
         * Use the message of the exception for all responses, except for those with a 5xx status. An unreadable request
         * body, a value of the wrong type and a failed call to another service have a neutral message, and a message that
         * was generated from the cause is replaced by the one of the cause.
         */
        CLIENT_ERRORS,
        /**
         * Never use the message of the exception.
         */
        NEVER
    }

    public static class Response {
        /**
         * The format of the response.
         */
        private ResponseFormat format = ResponseFormat.STANDARD;

        /**
         * Whether the response contains the HTTP status. Problem Detail responses always do.
         */
        private boolean includeStatus = false;

        /**
         * When the response contains the message of the exception. Otherwise, it contains the standard text of the HTTP
         * status, such as Internal Server Error. A configured message is always used.
         */
        private IncludeMessage includeMessage = IncludeMessage.CLIENT_ERRORS;

        /**
         * Whether field errors contain the path of the field.
         */
        private boolean includePath = true;

        /**
         * Whether the response contains the value that was rejected. Such a value can be a password or other personal
         * data.
         */
        private boolean includeRejectedValue = true;

        /**
         * Whether the response contains the status and the body that another service returned, when a call to it failed.
         * Meant for development, because it can contain internal details of that service.
         */
        private boolean includeRemoteError = false;

        private FieldNames fieldNames = new FieldNames();

        private ProblemDetail problemDetail = new ProblemDetail();

        public ResponseFormat getFormat() {
            return format;
        }

        public void setFormat(ResponseFormat format) {
            this.format = format;
        }

        public boolean isIncludeStatus() {
            return includeStatus;
        }

        public void setIncludeStatus(boolean includeStatus) {
            this.includeStatus = includeStatus;
        }

        public IncludeMessage getIncludeMessage() {
            return includeMessage;
        }

        public void setIncludeMessage(IncludeMessage includeMessage) {
            this.includeMessage = includeMessage;
        }

        public boolean isIncludePath() {
            return includePath;
        }

        public void setIncludePath(boolean includePath) {
            this.includePath = includePath;
        }

        public boolean isIncludeRejectedValue() {
            return includeRejectedValue;
        }

        public void setIncludeRejectedValue(boolean includeRejectedValue) {
            this.includeRejectedValue = includeRejectedValue;
        }

        public boolean isIncludeRemoteError() {
            return includeRemoteError;
        }

        public void setIncludeRemoteError(boolean includeRemoteError) {
            this.includeRemoteError = includeRemoteError;
        }

        public FieldNames getFieldNames() {
            return fieldNames;
        }

        public void setFieldNames(FieldNames fieldNames) {
            this.fieldNames = fieldNames;
        }

        public ProblemDetail getProblemDetail() {
            return problemDetail;
        }

        public void setProblemDetail(ProblemDetail problemDetail) {
            this.problemDetail = problemDetail;
        }
    }

    public static class RemoteCalls {
        /**
         * HTTP status of the response when a call to another service with RestClient, RestTemplate or WebClient failed. A
         * status for the exception class in error.handling.http-statuses wins.
         */
        private HttpStatus httpStatus = HttpStatus.INTERNAL_SERVER_ERROR;

        /**
         * Code in the response when a call to another service with RestClient, RestTemplate or WebClient failed. A code for
         * the exception class in error.handling.codes wins.
         */
        private String code = "REMOTE_CALL_FAILED";

        /**
         * Message in the response when a call to another service with RestClient, RestTemplate or WebClient failed. It is
         * used for every HTTP status. A message for the exception class in error.handling.messages wins.
         */
        @Nullable
        private String message;

        public HttpStatus getHttpStatus() {
            return httpStatus;
        }

        public void setHttpStatus(HttpStatus httpStatus) {
            this.httpStatus = httpStatus;
        }

        public String getCode() {
            return code;
        }

        public void setCode(String code) {
            this.code = code;
        }

        @Nullable
        public String getMessage() {
            return message;
        }

        public void setMessage(@Nullable String message) {
            this.message = message;
        }
    }

    public static class ProblemDetail {
        /**
         * Prefix of the type in Problem Detail responses, usually a URL.
         */
        private String typePrefix = "";

        /**
         * Whether the type in Problem Detail responses is in kebab-case, such as user-not-found for the code
         * USER_NOT_FOUND.
         */
        private boolean kebabCaseType = true;

        public String getTypePrefix() {
            return typePrefix;
        }

        public void setTypePrefix(String typePrefix) {
            this.typePrefix = typePrefix;
        }

        public boolean isKebabCaseType() {
            return kebabCaseType;
        }

        public void setKebabCaseType(boolean kebabCaseType) {
            this.kebabCaseType = kebabCaseType;
        }
    }

    public static class FieldNames {
        /**
         * Name of the field with the error code.
         */
        private String code = "code";
        /**
         * Name of the field with the message.
         */
        private String message = "message";
        /**
         * Name of the field with the HTTP status. Not used in Problem Detail responses.
         */
        private String status = "status";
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
        /**
         * Name of the field with the name of the invalid property, in a field error.
         */
        private String property = "property";
        /**
         * Name of the field with the rejected value, in a field error or a parameter error.
         */
        private String rejectedValue = "rejectedValue";
        /**
         * Name of the field with the path of the invalid property, in a field error.
         */
        private String path = "path";
        /**
         * Name of the field with the name of the invalid parameter, in a parameter error.
         */
        private String parameter = "parameter";
        /**
         * Name of the field with what another service returned, if include-remote-error is on.
         */
        private String remoteError = "remoteError";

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

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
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

        public String getProperty() {
            return property;
        }

        public void setProperty(String property) {
            this.property = property;
        }

        public String getRejectedValue() {
            return rejectedValue;
        }

        public void setRejectedValue(String rejectedValue) {
            this.rejectedValue = rejectedValue;
        }

        public String getPath() {
            return path;
        }

        public void setPath(String path) {
            this.path = path;
        }

        public String getParameter() {
            return parameter;
        }

        public void setParameter(String parameter) {
            this.parameter = parameter;
        }

        public String getRemoteError() {
            return remoteError;
        }

        public void setRemoteError(String remoteError) {
            this.remoteError = remoteError;
        }
    }
}
