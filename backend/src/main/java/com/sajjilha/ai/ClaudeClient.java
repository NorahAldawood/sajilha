package com.sajjilha.ai;

import com.sajjilha.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class ClaudeClient {
    private static final Logger log = LoggerFactory.getLogger(ClaudeClient.class);
    static final String API_VERSION = "2023-06-01";

    private final AppProperties.Ai props;
    private final HttpClient http;
    private final JsonMapper json = JsonMapper.builder().build();

    public ClaudeClient(AppProperties props) {
        this.props = props.ai();
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .proxy(ProxySelector.getDefault())
                .build();
    }

    public boolean enabled() {
        return props.enabled();
    }

    public static class AiException extends RuntimeException {
        public AiException(String message) {
            super(message);
        }

        public AiException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    public static Map<String, Object> text(String text) {
        return Map.of("type", "text", "text", text);
    }

    public static Map<String, Object> image(String mediaType, String base64) {
        return Map.of("type", "image", "source", Map.of("type", "base64", "media_type", mediaType, "data", base64));
    }

    public JsonNode callTool(String system, List<Map<String, Object>> content, String toolName, String toolDescription,
                             Map<String, Object> schema, int maxTokens) {
        if (!enabled()) {
            throw new AiException("AI is not configured");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", props.model());
        body.put("max_tokens", maxTokens);
        body.put("system", system);
        body.put("tools", List.of(Map.of("name", toolName, "description", toolDescription, "input_schema", schema)));
        body.put("tool_choice", Map.of("type", "tool", "name", toolName));
        body.put("messages", List.of(Map.of("role", "user", "content", content)));

        HttpRequest request = HttpRequest.newBuilder(URI.create(props.baseUrl().replaceAll("/+$", "") + "/v1/messages"))
                .timeout(props.timeout())
                .header("content-type", "application/json")
                .header("x-api-key", props.apiKey())
                .header("anthropic-version", API_VERSION)
                .POST(HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(body)))
                .build();
        HttpResponse<byte[]> response;
        try {
            response = http.send(request, HttpResponse.BodyHandlers.ofByteArray());
        } catch (IOException e) {
            log.warn("Claude API unreachable: {}", e.getClass().getSimpleName());
            throw new AiException("Claude API unreachable", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AiException("Interrupted", e);
        }
        if (response.statusCode() / 100 != 2) {
            log.warn("Claude API answered {}: {}", response.statusCode(), abbreviate(new String(response.body())));
            throw new AiException("Claude API status " + response.statusCode());
        }
        JsonNode root = json.readTree(response.body());
        for (JsonNode block : root.path("content")) {
            if ("tool_use".equals(block.path("type").asString()) && toolName.equals(block.path("name").asString())) {
                return block.path("input");
            }
        }
        if ("max_tokens".equals(root.path("stop_reason").asString())) {
            throw new AiException("Answer cut off at max_tokens");
        }
        throw new AiException("No tool answer in the response");
    }

    private static String abbreviate(String s) {
        return s.length() <= 300 ? s : s.substring(0, 300) + "…";
    }
}
