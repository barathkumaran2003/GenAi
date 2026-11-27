package com.memoryai.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class EmbeddingService {
    private final String apiKey;
    private final String model;
    private final int dimensions;
    private final WebClient client = WebClient.builder().build();

    public EmbeddingService(@Value("${app.gemini.api-key}") String apiKey,
                            @Value("${app.gemini.embedding-model:text-embedding-004}") String model,
                            @Value("${app.vector.dimensions:768}") int dimensions) {
        this.apiKey = apiKey;
        this.model = model;
        this.dimensions = dimensions;
    }

    public List<Float> embed(String text) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("AI provider is not configured. Set GEMINI_API_KEY.");
        }

        Map<String, Object> body = Map.of(
                "model", "models/" + model,
                "content", Map.of("parts", List.of(Map.of("text", text)))
        );

        Map<?, ?> response;
        try {
            response = client.post()
                    .uri("https://generativelanguage.googleapis.com/v1beta/models/" + model
                            + ":embedContent?key=" + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block(Duration.ofSeconds(60));
        } catch (Exception e) {
            throw new IllegalStateException("Embedding request failed: " + e.getMessage(), e);
        }

        if (response == null) {
            throw new IllegalStateException("Embedding provider returned an empty response");
        }
        Map<?, ?> embedding = (Map<?, ?>) response.get("embedding");
        if (embedding == null || !(embedding.get("values") instanceof List<?> values)) {
            throw new IllegalStateException("Embedding provider returned no vectors");
        }

        List<Float> result = values.stream().map(v -> ((Number) v).floatValue()).toList();
        if (result.size() != dimensions) {
            throw new IllegalStateException("Expected embedding dimension " + dimensions
                    + " but received " + result.size());
        }
        return result;
    }
}
