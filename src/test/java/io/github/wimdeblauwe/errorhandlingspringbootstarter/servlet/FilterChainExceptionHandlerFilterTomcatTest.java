package io.github.wimdeblauwe.errorhandlingspringbootstarter.servlet;

import jakarta.servlet.Filter;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServlet;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.boot.tomcat.autoconfigure.servlet.TomcatServletWebServerAutoConfiguration;
import org.springframework.boot.web.server.servlet.context.AnnotationConfigServletWebServerApplicationContext;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIOException;

/**
 * Uses a real server, because the mock response is less strict about a body that was already written.
 */
@SuppressWarnings("NullAway")
class FilterChainExceptionHandlerFilterTomcatTest {

    @Test
    void bodyWrittenWithTheOutputStreamIsReplaced() {
        HttpResponse<byte[]> response = send(res -> {
            res.setContentLength(1000);
            res.getOutputStream().write("half a response".getBytes(StandardCharsets.UTF_8));
        });

        assertThat(response.statusCode()).isEqualTo(500);
        assertThat(response.headers().firstValue("Content-Type")).contains("application/json;charset=UTF-8");
        assertThat(new String(response.body(), StandardCharsets.UTF_8)).isEqualTo("{\"code\":\"RUNTIME\",\"message\":\"Error: é\"}");
    }

    @Test
    void bodyWrittenWithTheWriterIsReplaced() {
        HttpResponse<byte[]> response = send(res -> res.getWriter().write("half a response"));

        assertThat(response.statusCode()).isEqualTo(500);
        // The encoding can't be changed after the writer was used
        assertThat(response.headers().firstValue("Content-Type")).contains("application/json;charset=ISO-8859-1");
        assertThat(new String(response.body(), StandardCharsets.ISO_8859_1)).isEqualTo("{\"code\":\"RUNTIME\",\"message\":\"Error: é\"}");
    }

    @Test
    void connectionIsClosedWhenPartOfTheResponseWasAlreadySent() {
        assertThatIOException().isThrownBy(() -> sendRequest(res -> {
            res.getOutputStream().write("half a response".getBytes(StandardCharsets.UTF_8));
            res.flushBuffer();
        }));
    }

    private static HttpResponse<byte[]> send(ResponseWriter responseWriter) {
        try {
            return sendRequest(responseWriter);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    /**
     * Sends a request to a filter that first runs the given code and then throws an exception.
     */
    private static HttpResponse<byte[]> sendRequest(ResponseWriter responseWriter) throws IOException {
        Filter failingFilter = (request, response, chain) -> {
            responseWriter.write(response);
            throw new RuntimeException("Error: é");
        };
        ResultHolder holder = new ResultHolder();
        new WebApplicationContextRunner(AnnotationConfigServletWebServerApplicationContext::new)
                .withConfiguration(AutoConfigurations.of(JacksonAutoConfiguration.class,
                                                         TomcatServletWebServerAutoConfiguration.class,
                                                         ServletErrorHandlingConfiguration.class))
                .withPropertyValues("server.port=0", "error.handling.servlet.handle-filter-exceptions=true",
                                    "error.handling.response.include-message=always")
                .withBean("failingFilter", Filter.class, () -> failingFilter)
                // Without a servlet for the path, Tomcat does not run the filters
                .withBean("servlet", HttpServlet.class, () -> new HttpServlet() {
                })
                .run(context -> {
                    int port = ((AnnotationConfigServletWebServerApplicationContext) context.getSourceApplicationContext()).getWebServer().getPort();
                    HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/test")).build();
                    try {
                        holder.response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofByteArray());
                    } catch (IOException e) {
                        holder.exception = e;
                    }
                });
        if (holder.exception != null) {
            throw holder.exception;
        }
        return holder.response;
    }

    private static class ResultHolder {
        private HttpResponse<byte[]> response;
        private IOException exception;
    }

    private interface ResponseWriter {
        void write(ServletResponse response) throws IOException;
    }
}
